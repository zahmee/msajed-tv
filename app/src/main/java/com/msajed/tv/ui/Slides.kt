package com.msajed.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.data.SlidePictures
import com.msajed.tv.domain.DayTimes
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.ScreenPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.time.ZonedDateTime

/** What takes a turn: a text, or a picture that has already been read. */
private data class Slide(val text: String = "", val picture: ImageBitmap? = null)

/**
 * [home], and after each while one full-screen message or picture. The clock and the next adhan stay
 * at the top of them all, so nobody has to wait to know the time.
 */
@Composable
internal fun WithSlides(
    now: ZonedDateTime, today: DayTimes, phase: ScreenPhase.Normal,
    cfg: MosqueConfig, f: Formatters, pictures: List<File>, home: @Composable () -> Unit,
) {
    val sources: List<Any> = remember(today.date, cfg, pictures) {
        cfg.announcements.filter { it.fullScreen && it.isShownOn(today.date, cfg.hijri) }.map { it.text } + pictures
    }
    if (sources.isEmpty()) return home()
    var shown by remember(sources) { mutableStateOf<Slide?>(null) }
    LaunchedEffect(sources) {
        var i = 0
        while (true) {
            delay(cfg.homeSeconds * 1000L)
            val source = sources[i]
            i = (i + 1) % sources.size
            shown = if (source is File) {
                // A picture that can't be read loses its turn.
                val picture = withContext(Dispatchers.IO) { SlidePictures.load(source) } ?: continue
                Slide(picture = picture.asImageBitmap())
            } else Slide(source as String)
            delay(cfg.slideSeconds * 1000L)
            shown = null
        }
    }
    AnimatedContent(targetState = shown, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "slide") { slide ->
        if (slide == null) home() else SlideLayout(slide, now, today, phase, f)
    }
}

@Composable
private fun SlideLayout(slide: Slide, now: ZonedDateTime, today: DayTimes, phase: ScreenPhase.Normal, f: Formatters) {
    Column(Modifier.fillMaxSize().background(Bg)) {
        Row(
            Modifier.fillMaxWidth().height(62.dp).background(CardBg).padding(horizontal = 32.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(f.clock(now), color = Soft, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(f.amPm(now), color = Soft.copy(alpha = .7f), fontSize = 22.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("متبقي على أذان ${nextName(today, phase)}", color = Soft, fontSize = 22.sp)
                Text(f.remaining(Duration.between(now, phase.nextAdhan)), color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.fillMaxWidth().height(2.dp).background(Gold))
        if (slide.picture != null) {
            Image(slide.picture, contentDescription = null, Modifier.weight(1f).fillMaxWidth(), contentScale = ContentScale.Fit)
        } else {
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 64.dp, vertical = 24.dp), contentAlignment = Alignment.Center) {
                BasicText(
                    slide.text,
                    style = TextStyle(color = Soft, fontFamily = AppFont, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                        lineHeight = 1.5.em, lineBreak = LineBreak.Heading),
                    autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = 68.sp, stepSize = 2.sp),
                )
            }
        }
    }
}
