package com.msajed.tv.ui.phone

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.msajed.tv.data.Content
import com.msajed.tv.data.ContentItem
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.PrayerCalculator
import com.msajed.tv.ui.Gold
import com.msajed.tv.ui.Soft
import java.time.ZonedDateTime

private enum class AdhkarSet(val arabic: String) { PRAYER("بعد الصلاة"), MORNING("الصباح"), EVENING("المساء") }

/** The same reviewed texts as on the display (Content.kt), to be read at one's own pace. */
@Composable
internal fun PhoneAdhkar(now: ZonedDateTime, cfg: MosqueConfig) {
    val today = remember(now.toLocalDate(), cfg) { PrayerCalculator.compute(now.toLocalDate(), cfg) }
    // Some are said after Fajr and Maghrib only; before today's Fajr the last prayer was Isha.
    val last = Prayer.entries.lastOrNull { !today.adhanOf(it).isAfter(now) } ?: Prayer.ISHA
    var set by rememberSaveable { mutableStateOf(AdhkarSet.PRAYER) }
    val items = remember(set, last) {
        when (set) {
            AdhkarSet.PRAYER -> Content.afterPrayer(last)
            AdhkarSet.MORNING -> Content.dayAdhkar(morning = true)
            AdhkarSet.EVENING -> Content.dayAdhkar(morning = false)
        }
    }
    key(set) { // each set starts from its first text
        LazyColumn(
            Modifier.widthIn(max = PAGE_WIDTH).fillMaxWidth(), rememberLazyListState(), PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                PageTitle("الأذكار", onBack = null)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdhkarSet.entries.forEach { s -> Choice(s.arabic, s == set, Modifier.weight(1f)) { set = s } }
                }
            }
            if (set == AdhkarSet.PRAYER) item { PhoneNote("أذكار ما بعد صلاة ${today.nameOf(last)}. بعد الفجر والمغرب أذكار تزيد على غيرهما.") }
            items(items) { TextCard(it) }
            item { PhoneNote("قورنت النصوص بمصادرها المذكورة، وليست هذه المقارنة إجازة شرعية من عالم.") }
        }
    }
}

@Composable
private fun TextCard(item: ContentItem) {
    PhoneCard {
        Text(item.text, Modifier.fillMaxWidth(), color = Soft, fontSize = 21.sp, lineHeight = 38.sp, textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(lineBreak = LineBreak.Paragraph))
        if (item.note.isNotBlank()) Text(item.note, Modifier.fillMaxWidth(), color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center)
        if (item.source.isNotBlank()) Text(item.source, Modifier.fillMaxWidth(), color = Soft.copy(alpha = .75f), fontSize = 14.sp, lineHeight = 22.sp,
            textAlign = TextAlign.Center)
    }
}
