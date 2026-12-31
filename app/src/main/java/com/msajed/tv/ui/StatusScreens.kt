package com.msajed.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
internal fun StatusScreen(title: String, message: String, action: String, onAction: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.fillMaxSize().background(Bg).padding(40.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)) {
        Text(title, color = Gold, fontSize = 36.sp)
        Text(message, color = Soft, fontSize = 24.sp, textAlign = TextAlign.Center)
        ActionButton(action, true, Modifier.focusRequester(focus), onClick = onAction)
    }
}

@Composable
internal fun ClockVerificationScreen(now: ZonedDateTime, canConfirm: Boolean, saving: Boolean, error: String?, message: String, onDateSettings: () -> Unit, onConfirm: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(canConfirm) { focus.requestFocus() }
    Column(Modifier.fillMaxSize().background(Bg).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
        Text("التحقق من ساعة المسجد", color = Gold, fontSize = 36.sp)
        Text(now.format(DateTimeFormatter.ofPattern("yyyy/MM/dd   HH:mm:ss")), color = Soft, fontSize = 44.sp)
        Text("بتوقيت السعودية", color = Soft, fontSize = 18.sp)
        Text(message, color = Soft, fontSize = 22.sp, textAlign = TextAlign.Center)
        // The only English in the app: a device outside Saudi Arabia, such as a store reviewer's, stops here.
        if (!canConfirm) Text("This display is for mosques in Saudi Arabia. Set the device to the current date and the Riyadh time zone, GMT+3.",
            color = Soft.copy(alpha = .8f), fontSize = 17.sp, textAlign = TextAlign.Center,
            style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr))
        error?.let { Text(it, color = Gold, fontSize = 18.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ActionButton("ضبط الوقت", false, Modifier.focusRequester(focus)) { if (!saving) onDateSettings() }
            if (canConfirm) ActionButton(if (saving) "جارٍ الحفظ…" else "راجعت التاريخ والوقت، وهما صحيحان", true) { if (!saving) onConfirm() }
        }
    }
}
