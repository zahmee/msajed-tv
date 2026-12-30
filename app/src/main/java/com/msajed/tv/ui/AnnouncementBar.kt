package com.msajed.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import com.msajed.tv.domain.MosqueConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import java.time.LocalDate

private val BAR_HEIGHT = 50.dp
private const val SCROLL_DP_PER_SECOND = 70

/**
 * [content] above a bar with the announcements of [date]. The screens are laid out for the full
 * height, so they are scaled down a little to make room instead of being squeezed.
 */
@Composable
internal fun WithAnnouncements(date: LocalDate, cfg: MosqueConfig, content: @Composable () -> Unit) {
    val messages = remember(date, cfg) {
        cfg.announcements.filter { it.isShownOn(date, cfg.hijri) }.map { it.text }
    }
    if (messages.isEmpty()) return content()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val scale = 1 - BAR_HEIGHT / maxHeight
        Column {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density * scale, density.fontScale), content = content,
                )
            }
            AnnouncementBar(messages)
        }
    }
}

/** Shows the messages in turn; one that is too long is read from its start to its end by scrolling. */
@Composable
private fun AnnouncementBar(messages: List<String>) {
    var index by remember(messages) { mutableIntStateOf(0) }
    val speed = with(LocalDensity.current) { SCROLL_DP_PER_SECOND.dp.toPx() }
    Column(Modifier.fillMaxWidth().height(BAR_HEIGHT).background(CardBg)) {
        Spacer(Modifier.fillMaxWidth().height(2.dp).background(Gold))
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
