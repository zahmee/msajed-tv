package com.msajed.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.domain.Approach
import com.msajed.tv.domain.DayTimes
import com.msajed.tv.domain.FastingDay
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Reminder
import com.msajed.tv.domain.Reminders
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

private val BAR_HEIGHT = 50.dp
private const val SCROLL_DP_PER_SECOND = 70

/**
 * [content] above a bar with the messages and reminders of the day, and under it the bar of [approach]. The screens
 * are laid out for the full height, so they are scaled down a little to make room instead of being squeezed.
 */
@Composable
internal fun WithBars(
    now: ZonedDateTime, today: DayTimes, cfg: MosqueConfig, f: Formatters,
    approach: Approach? = null, announcements: Boolean = true, content: @Composable () -> Unit,
) {
    val messages = remember(now.truncatedTo(ChronoUnit.MINUTES), today, cfg, announcements) {
        if (!announcements) emptyList() else Reminders.at(now, today, cfg).map { it.text(f) } +
            cfg.announcements.filter { !it.fullScreen && it.isShownOn(today.date, cfg.hijri) }.map { it.text }
    }
    val bars = (if (messages.isEmpty()) 0.dp else BAR_HEIGHT) + (if (approach == null) 0.dp else APPROACH_HEIGHT)
    if (bars == 0.dp) return content()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val scale = 1 - bars / maxHeight
        Column {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density * scale, density.fontScale), content = content,
                )
            }
            if (messages.isNotEmpty()) AnnouncementBar(messages)
            if (approach != null) ApproachBar(approach)
        }
    }
}

internal fun Reminder.text(f: Formatters): String = when (this) {
    is Reminder.EidPrayer -> "صلاة عيد ${if (adha) "الأضحى" else "الفطر"} " +
        when (daysLeft) { 0 -> "اليوم "; 1 -> "غداً "; else -> "" } + "الساعة ${f.timeOfDay(at.toLocalTime())}"
    is Reminder.Duha -> "وقت صلاة الضحى من ${f.timeOfDay(from.toLocalTime())} إلى ${f.timeOfDay(to.toLocalTime())}"
    is Reminder.Night -> "منتصف الليل ${f.timeOfDay(middle.toLocalTime())}، ويبدأ الثلث الأخير ${f.timeOfDay(lastThird.toLocalTime())}"
    is Reminder.Fasting -> when (day) {
        FastingDay.ARAFAH -> "غداً يوم عرفة، وصيامه لغير الحاج يكفّر السنة الماضية والباقية (رواه مسلم ١١٦٢)"
        FastingDay.ASHURA -> "غداً يوم عاشوراء، وصيامه يكفّر السنة الماضية (رواه مسلم ١١٦٢)"
        FastingDay.TASUA -> "غداً التاسع من محرم، ويُستحب صيامه مع عاشوراء بعده (رواه مسلم ١١٣٤)"
        FastingDay.SIX_OF_SHAWWAL -> "من صام رمضان ثم أتبعه ستاً من شوال كان كصيام الدهر (رواه مسلم ١١٦٤)"
        FastingDay.WHITE_DAYS -> "غداً أول الأيام البيض، وهي ١٣ و١٤ و١٥ من الشهر، ويُستحب صيامها (رواه الترمذي ٧٦١)"
        FastingDay.MONDAY, FastingDay.THURSDAY ->
            "غداً ${if (day == FastingDay.MONDAY) "الاثنين" else "الخميس"}، وكان النبي صلى الله عليه وسلم يتحرّى صوم الاثنين والخميس (رواه الترمذي ٧٤٥)"
    }
}

/** Shows the messages in turn; one that is too long is read from its start to its end by scrolling. */
@Composable
private fun AnnouncementBar(messages: List<String>) {
    var index by remember(messages) { mutableIntStateOf(0) }
    val speed = with(LocalDensity.current) { SCROLL_DP_PER_SECOND.dp.toPx() }
    Column(Modifier.fillMaxWidth().height(BAR_HEIGHT).drift().bleed(CardBg)) {
        Spacer(Modifier.fillMaxWidth().height(2.dp).bleed(Gold, below = false))
        AnimatedContent(
            targetState = messages to index, modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "announcement",
        ) { (list, i) ->
            val scroll = rememberScrollState()
            LaunchedEffect(list, i) {
                val hidden = snapshotFlow { scroll.maxValue }.first { it != Int.MAX_VALUE } // measured
                if (hidden == 0) {
                    if (list.size == 1) return@LaunchedEffect
                    delay(10_000)
                } else do {
                    scroll.scrollTo(0)
                    delay(4_000)
                    scroll.animateScrollTo(hidden, tween((hidden / speed * 1000).toInt(), easing = LinearEasing))
                    delay(4_000)
                } while (list.size == 1)
                index = (i + 1) % list.size
            }
            Box(Modifier.fillMaxSize().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
                Text(list[i], Modifier.horizontalScroll(scroll, enabled = false), color = Soft, fontSize = 25.sp,
                    fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
            }
        }
    }
}
