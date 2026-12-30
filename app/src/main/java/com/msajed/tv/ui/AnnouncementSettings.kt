package com.msajed.tv.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.msajed.tv.domain.Announcement
import com.msajed.tv.domain.AnnouncementDays
import com.msajed.tv.domain.HijriCalendar
import com.msajed.tv.domain.HijriMonth
import java.time.DayOfWeek
import java.time.LocalDate

/** The list of messages; OK on one opens its text and days under it. */
@Composable
internal fun AnnouncementSettings(
    list: List<Announcement>,
    today: LocalDate,
    hijri: HijriCalendar,
    f: Formatters,
    onChange: (List<Announcement>) -> Unit,
) {
    var open by remember { mutableStateOf<Int?>(null) }
    var deletions by remember { mutableIntStateOf(0) }
    val addRow = remember { FocusRequester() }
    LaunchedEffect(deletions) { if (deletions > 0) addRow.requestFocus() } // the focused row is gone

    Hint("في شريط أسفل الشاشة الرئيسية وشاشة الإقامة، أو على كامل الشاشة بالتناوب مع الرئيسية")
    list.forEachIndexed { i, ad ->
        fun update(changed: Announcement) = onChange(list.toMutableList().also { it[i] = changed })
        ActionRow(ad.text.ifBlank { "إعلان بلا نص" }, daysText(ad.days, f) + if (ad.fullScreen) "، كامل الشاشة" else "", longLabel = true) {
            open = if (open == i) null else i
        }
        if (open == i) {
            Column(
                Modifier.fillMaxWidth().border(2.dp, Gold.copy(alpha = .5f), rowShape).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                EditRow("النص", ad.text, { update(ad.copy(text = it.take(if (ad.fullScreen) Announcement.MAX_FULL_LENGTH else Announcement.MAX_LENGTH))) },
                    placeholder = "اكتب الإعلان", editAtOnce = ad.text.isEmpty())
                StepperRow("المكان", if (ad.fullScreen) "كامل الشاشة" else "الشريط السفلي",
                    onDec = { update(ad.copy(fullScreen = !ad.fullScreen)) }, onInc = { update(ad.copy(fullScreen = !ad.fullScreen)) })
                AnnouncementDaysRows(ad.days, today, hijri, f) { update(ad.copy(days = it)) }
                ActionRow("حذف الإعلان", "اضغط موافق") {
                    open = null
                    deletions++
                    onChange(list.filterIndexed { n, _ -> n != i })
                }
            }
        }
    }
    if (list.size < Announcement.MAX_COUNT) {
        ActionRow("إضافة إعلان", "اضغط موافق", Modifier.focusRequester(addRow)) {
            open = list.size
            onChange(list + Announcement(""))
        }
    }
}

@Composable
private fun AnnouncementDaysRows(
    days: AnnouncementDays, today: LocalDate, hijri: HijriCalendar, f: Formatters, onChange: (AnnouncementDays) -> Unit,
) {
    val date = hijri.fromGregorian(today)
    val kinds = listOf(
        "كل يوم" to AnnouncementDays.Daily,
        "يوم في الأسبوع" to AnnouncementDays.Weekly(DayOfWeek.FRIDAY),
        "تاريخ هجري كل سنة" to AnnouncementDays.Hijri(date?.month ?: 1, date?.day ?: 1),
        "موقوف" to AnnouncementDays.Off,
    )
    val kind = kinds.indexOfFirst { it.second::class == days::class }
    fun kindBy(step: Int) = onChange(kinds[(kind + step).mod(kinds.size)].second)
    StepperRow("يظهر", kinds[kind].first, onDec = { kindBy(-1) }, onInc = { kindBy(+1) })
    when (days) {
        is AnnouncementDays.Weekly -> StepperRow("اليوم", f.dayName(days.day),
            onDec = { onChange(days.copy(day = days.day - 1)) }, onInc = { onChange(days.copy(day = days.day + 1)) })
        is AnnouncementDays.Hijri -> {
            fun wrap(value: Int, count: Int) = (value - 1).mod(count) + 1
            StepperRow("الشهر", monthName(days.month),
                onDec = { onChange(days.copy(month = wrap(days.month - 1, 12))) },
                onInc = { onChange(days.copy(month = wrap(days.month + 1, 12))) })
            StepperRow("يبدأ يوم", f.number(days.day),
                onDec = { onChange(days.copy(day = wrap(days.day - 1, 30))) },
                onInc = { onChange(days.copy(day = wrap(days.day + 1, 30))) })
            StepperRow("المدة", f.days(days.length),
                onDec = { onChange(days.copy(length = (days.length - 1).coerceAtLeast(1))) },
                onInc = { onChange(days.copy(length = (days.length + 1).coerceAtMost(30))) })
        }
        else -> Unit
    }
}

private fun monthName(month: Int) = HijriMonth(1, month).arabic

private fun daysText(days: AnnouncementDays, f: Formatters): String = when (days) {
    AnnouncementDays.Daily -> "كل يوم"
    AnnouncementDays.Off -> "موقوف"
    is AnnouncementDays.Weekly -> "يوم ${f.dayName(days.day)}"
    is AnnouncementDays.Hijri -> "${f.number(days.day)} ${monthName(days.month)}" +
        if (days.length > 1) "، ${f.days(days.length)}" else ""
}
