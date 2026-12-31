package com.msajed.tv.ui.phone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.BuildConfig
import com.msajed.tv.domain.DisplayStyle
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.PrayerCalculator
import com.msajed.tv.ui.AboutScreen
import com.msajed.tv.ui.Formatters
import com.msajed.tv.ui.Gold
import com.msajed.tv.ui.PrivacyScreen
import com.msajed.tv.ui.Soft
import com.msajed.tv.ui.palette
import com.msajed.tv.ui.toggleFixedIqama
import com.msajed.tv.ui.withAdjustment
import com.msajed.tv.ui.withIqama
import java.time.LocalDate
import kotlin.math.abs

private enum class SettingsPage { MAIN, PRIVACY, ABOUT }

/** The settings that matter on a phone. Those of the display alone stay on the TV, where they are seen at work. */
@Composable
internal fun PhoneSettings(
    c: MosqueConfig, today: LocalDate, f: Formatters, saveFailed: Boolean, onPlace: () -> Unit, onDisplay: () -> Unit, onChange: (MosqueConfig) -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    BackHandler(enabled = page != SettingsPage.MAIN) { page = SettingsPage.MAIN }
    when (page) {
        SettingsPage.PRIVACY -> return PrivacyScreen(inDialog = false) { page = SettingsPage.MAIN }
        SettingsPage.ABOUT -> return AboutScreen(f, inDialog = false) { page = SettingsPage.MAIN }
        SettingsPage.MAIN -> Unit
    }
    val day = remember(today, c) { PrayerCalculator.compute(today, c) }
    fun signed(n: Int, unit: String) = if (n == 0) "بدون" else "${if (n > 0) "+" else "-"}${f.number(abs(n))} $unit"

    PhonePage("الإعدادات", onBack = null) {
        if (saveFailed) PhoneCard { PhoneNote("تعذّر حفظ آخر تعديل. تحقق من مساحة التخزين، ثم أعد التعديل.", color = Gold) }

        PhoneCard(title = "المكان") {
            LinkRow(c.cityName.ifEmpty { "موقعك" }, "تغيير", onPlace)
            PhoneNote("اسم المسجد، ويظهر في شاشة المسجد:")
            PhoneField(c.mosqueName, "بدون اسم", "اسم المسجد") { onChange(c.copy(mosqueName = it.take(60))) }
        }

        PhoneCard(title = "إقامة مسجدك") {
            PhoneNote("اضبطها كما في مسجدك: بعد الأذان بدقائق، أو في ساعة ثابتة.")
            Prayer.entries.forEach { p ->
                val fixed = c.iqamaFixed[p]
                StepRow(p.arabic, if (fixed == null) f.minutes(c.iqamaOf(p)) else f.timeOfDay(fixed),
                    onDec = { onChange(c.withIqama(p, -1)) }, onInc = { onChange(c.withIqama(p, +1)) }) {
                    Box(
                        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp))
                            .selectable(fixed != null, role = Role.Switch) { onChange(c.toggleFixedIqama(p, day.adhanOf(p).toLocalTime())) },
                        contentAlignment = Alignment.CenterStart,
                    ) { Text(if (fixed == null) "بعد الأذان ▾" else "ساعة ثابتة ▾", color = Gold.copy(alpha = .9f), fontSize = 15.sp) }
                }
                if (fixed != null && !fixed.isAfter(day.adhanOf(p).toLocalTime()))
                    PhoneNote("أذان اليوم بعد هذه الساعة، فتُحسب إقامته بعد الأذان بـ ${f.minutes(c.iqamaOf(p), "دقيقتين")}.", color = Gold)
            }
            StepRow("خطبة الجمعة", f.minutes(c.jumuahMinutes),
                onDec = { onChange(c.copy(jumuahMinutes = (c.jumuahMinutes - 1).coerceIn(10, 90))) },
                onInc = { onChange(c.copy(jumuahMinutes = (c.jumuahMinutes + 1).coerceIn(10, 90))) })
        }

        PhoneCard(title = "التاريخ والأرقام") {
            StepRow("التاريخ الهجري", signed(c.hijriOffsetDays, "يوم"),
                onDec = { onChange(c.copy(hijriOffsetDays = (c.hijriOffsetDays - 1).coerceIn(-2, 2))) },
                onInc = { onChange(c.copy(hijriOffsetDays = (c.hijriOffsetDays + 1).coerceIn(-2, 2))) }) {
                Text("اليوم ${f.hijri(today)}", color = Soft.copy(alpha = .8f), fontSize = 14.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("أرقام ١٢٣", c.useArabicDigits, Modifier.weight(1f)) { onChange(c.copy(useArabicDigits = true)) }
                Choice("أرقام 123", !c.useArabicDigits, Modifier.weight(1f)) { onChange(c.copy(useArabicDigits = false)) }
            }
        }

        PhoneCard(title = "المظهر") {
            PhoneNote("ألوان التطبيق، وتصميم شاشة المسجد معها.")
            DisplayStyle.entries.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { s -> Swatch(s, s == c.displayStyle, Modifier.weight(1f)) { onChange(c.copy(displayStyle = s)) } }
                }
            }
        }

        PhoneCard(title = "تظهر مع المواقيت") {
            SwitchRow("تذكير بصيام الغد من عصر اليوم", c.fastingReminders) { onChange(c.copy(fastingReminders = it)) }
            SwitchRow("وقت الضحى ومنتصف الليل وثلثه الأخير", c.extraTimes) { onChange(c.copy(extraTimes = it)) }
        }

        PhoneCard(title = "تعديل المواقيت") {
            var open by rememberSaveable { mutableStateOf(false) }
            if (!open) LinkRow("عند وجود فرق عن التقويم الرسمي", "فتح") { open = true }
            else Prayer.entries.forEach { p ->
                val adj = c.adjustments[p] ?: 0
                StepRow(p.arabic, signed(adj, if (abs(adj) in 3..10) "دقائق" else "دقيقة"),
                    onDec = { onChange(c.withAdjustment(p, -1)) }, onInc = { onChange(c.withAdjustment(p, +1)) }) {
                    Text("الأذان ${f.time(day.adhanOf(p))}", color = Soft.copy(alpha = .8f), fontSize = 14.sp)
                }
            }
        }

        PhoneCard(Modifier.padding(bottom = 8.dp)) {
            LinkRow("عرض شاشة المسجد", onClick = onDisplay)
            LinkRow("سياسة الخصوصية") { page = SettingsPage.PRIVACY }
            LinkRow("حول التطبيق", "الإصدار ${f.digits(BuildConfig.VERSION_NAME)}") { page = SettingsPage.ABOUT }
        }
    }
}

@Composable
private fun Swatch(style: DisplayStyle, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = palette(style)
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.clip(shape).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(46.dp).background(p.bg, shape).border(if (selected) 3.dp else 1.dp, if (selected) Gold else Soft.copy(alpha = .4f), shape),
            contentAlignment = Alignment.Center) { Box(Modifier.size(18.dp).background(p.accent, CircleShape)) }
        Text(style.arabic, color = if (selected) Gold else Soft, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}
