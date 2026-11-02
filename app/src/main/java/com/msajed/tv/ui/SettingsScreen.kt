package com.msajed.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.data.Cities
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer

/**
 * First-run setup and later settings. Fully operable with a TV remote:
 * up/down to move, left/right to change a value, OK on the buttons.
 */
@OptIn(ExperimentalFoundationApi::class) // LocalBringIntoViewSpec
@Composable
fun SettingsScreen(
    initial: MosqueConfig,
    onSave: (MosqueConfig) -> Unit,
    onCancel: (() -> Unit)?,
) {
    var c by remember { mutableStateOf(initial) }
    val f = remember(c.useArabicDigits) { Formatters(c.useArabicDigits) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }
    BackHandler(enabled = onCancel != null) { onCancel?.invoke() }

    fun minutes(n: Int) = "${f.number(n)} دقيقة"
    fun signed(n: Int, unit: String) = when {
        n == 0 -> "بدون"
        n > 0 -> "+${f.number(n)} $unit"
        else -> "-${f.number(-n)} $unit"
    }

    // Compose's TV default keeps the focused row 30% down the screen, which pushes the title off
    // the top; scroll only as far as needed instead.
    CompositionLocalProvider(LocalBringIntoViewSpec provides MinimalScroll) {
        Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier
                    .widthIn(max = 1100.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 48.dp, vertical = 32.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("إعدادات شاشة المسجد", color = Gold, fontSize = 40.sp, fontWeight = FontWeight.Bold)
                Text(
                    "الأسهم أعلى وأسفل للتنقل، ويمين ويسار لتغيير القيمة",
                    color = Soft.copy(alpha = .7f), fontSize = 20.sp,
                )
                Spacer(Modifier.height(8.dp))
    
                NameRow(c.mosqueName, { c = c.copy(mosqueName = it) })
                // Initial focus on the city row so the on-screen keyboard doesn't pop up on entry.
                StepperRow("المدينة", c.cityName,
                    onDec = { c = c.withCity(-1) }, onInc = { c = c.withCity(+1) },
                    modifier = Modifier.focusRequester(first))
    
                Section("وقت الإقامة بعد الأذان")
                Prayer.entries.forEach { p ->
                    StepperRow("إقامة ${p.arabic}", minutes(c.iqamaOf(p)),
                        onDec = { c = c.withIqama(p, -1) }, onInc = { c = c.withIqama(p, +1) })
                }
                StepperRow("مدة الخطبة يوم الجمعة", minutes(c.jumuahMinutes),
                    onDec = { c = c.copy(jumuahMinutes = (c.jumuahMinutes - 1).coerceIn(10, 90)) },
                    onInc = { c = c.copy(jumuahMinutes = (c.jumuahMinutes + 1).coerceIn(10, 90)) })
    
                Section("الشاشات")
                StepperRow("الأدعية قبل الأذان", minutes(c.preAdhanMinutes),
                    onDec = { c = c.copy(preAdhanMinutes = (c.preAdhanMinutes - 1).coerceIn(0, 30)) },
                    onInc = { c = c.copy(preAdhanMinutes = (c.preAdhanMinutes + 1).coerceIn(0, 30)) })
                StepperRow("مدة شاشة الصلاة بعد الإقامة", minutes(c.inPrayerMinutes),
                    onDec = { c = c.copy(inPrayerMinutes = (c.inPrayerMinutes - 1).coerceIn(5, 60)) },
                    onInc = { c = c.copy(inPrayerMinutes = (c.inPrayerMinutes + 1).coerceIn(5, 60)) })
                StepperRow("أذكار بعد الصلاة",
                    if (c.postPrayerAdhkarMinutes == 0) "إيقاف" else minutes(c.postPrayerAdhkarMinutes),
                    onDec = { c = c.copy(postPrayerAdhkarMinutes = (c.postPrayerAdhkarMinutes - 1).coerceIn(0, 30)) },
                    onInc = { c = c.copy(postPrayerAdhkarMinutes = (c.postPrayerAdhkarMinutes + 1).coerceIn(0, 30)) })
                StepperRow("شكل الأرقام", if (c.useArabicDigits) "عربية ١٢٣" else "إنجليزية 123",
                    onDec = { c = c.copy(useArabicDigits = !c.useArabicDigits) },
                    onInc = { c = c.copy(useArabicDigits = !c.useArabicDigits) })
    
                Section("تصحيح الأوقات لمطابقة التقويم الرسمي")
                Prayer.entries.forEach { p ->
                    val adj = c.adjustments[p] ?: 0
                    StepperRow("تعديل ${p.arabic}", signed(adj, "دقيقة"),
                        onDec = { c = c.withAdjustment(p, -1) }, onInc = { c = c.withAdjustment(p, +1) })
                }
                StepperRow("تعديل التاريخ الهجري", signed(c.hijriOffsetDays, "يوم"),
                    onDec = { c = c.copy(hijriOffsetDays = (c.hijriOffsetDays - 1).coerceIn(-2, 2)) },
                    onInc = { c = c.copy(hijriOffsetDays = (c.hijriOffsetDays + 1).coerceIn(-2, 2)) })
    
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ActionButton("حفظ", primary = true) { onSave(c) }
                    if (onCancel != null) ActionButton("إلغاء", primary = false) { onCancel() }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/** Interface defaults = scroll the focused row just into view. */
private val MinimalScroll = object : BringIntoViewSpec {}

private fun MosqueConfig.withCity(step: Int): MosqueConfig {
    val list = Cities.saudi
    val i = list.indexOfFirst { it.name == cityName }.coerceAtLeast(0)
    val city = list[(i + step).mod(list.size)]
    return copy(cityName = city.name, latitude = city.latitude, longitude = city.longitude)
}

private fun MosqueConfig.withIqama(p: Prayer, step: Int) =
    copy(iqamaMinutes = iqamaMinutes + (p to (iqamaOf(p) + step).coerceIn(1, 60)))

private fun MosqueConfig.withAdjustment(p: Prayer, step: Int) =
    copy(adjustments = adjustments + (p to ((adjustments[p] ?: 0) + step).coerceIn(-15, 15)))

@Composable
private fun Section(title: String) {
    Text(title, color = Gold, fontSize = 26.sp, modifier = Modifier.padding(top = 18.dp))
}

private val rowShape = RoundedCornerShape(14.dp)

@Composable
private fun StepperRow(
    label: String,
    value: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key) {
                    Key.DirectionRight -> { onInc(); true }
                    Key.DirectionLeft -> { onDec(); true }
                    else -> false
                }
            }
            .focusable()
            .background(if (focused) Focus else CardBg, rowShape)
            .border(2.dp, if (focused) Gold else Color.Transparent, rowShape)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = Soft, fontSize = 24.sp)
        Text(
            if (focused) "‹  $value  ›" else value,
            color = if (focused) Gold else Soft, fontSize = 24.sp, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun NameRow(value: String, onChange: (String) -> Unit) {
    val modifier: Modifier = Modifier
    var focused by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (focused) Focus else CardBg, rowShape)
            .border(2.dp, if (focused) Gold else Color.Transparent, rowShape)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("اسم المسجد", color = Soft, fontSize = 24.sp)
        BasicTextField(
            value = value,
            onValueChange = { onChange(it.take(60)) },
            singleLine = true,
            textStyle = TextStyle(color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(Gold),
            modifier = modifier
                .widthIn(min = 300.dp, max = 600.dp)
                .onFocusChanged { focused = it.isFocused },
        )
    }
}

@Composable
private fun ActionButton(text: String, primary: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .background(
                when {
                    focused -> Gold
                    primary -> Focus
                    else -> CardBg
                },
                shape,
            )
            .border(2.dp, Gold, shape)
            .padding(horizontal = 48.dp, vertical = 14.dp),
    ) {
        Text(text, color = if (focused) Bg else Soft, fontSize = 26.sp, fontWeight = FontWeight.Bold)
    }
}
