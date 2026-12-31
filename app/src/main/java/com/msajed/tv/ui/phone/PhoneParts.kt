package com.msajed.tv.ui.phone

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.ui.AppFont
import com.msajed.tv.ui.Bg
import com.msajed.tv.ui.CardBg
import com.msajed.tv.ui.Focus
import com.msajed.tv.ui.Gold
import com.msajed.tv.ui.Soft
import kotlinx.coroutines.delay

/** Everything pressed by a finger is at least this high. */
internal val TOUCH = 48.dp
/** Lines longer than this are tiring to read, on a tablet or a turned phone. */
internal val PAGE_WIDTH = 600.dp
private val cardShape = RoundedCornerShape(18.dp)
private val controlShape = RoundedCornerShape(12.dp)

@Composable
internal fun PhoneCard(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().background(CardBg, cardShape).border(1.dp, Gold.copy(alpha = .28f), cardShape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (title != null) Text(title, Modifier.semantics { heading() }, color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

/** A scrolling page; one opened from a tab has its own way back. */
@Composable
internal fun PhonePage(title: String, onBack: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.widthIn(max = PAGE_WIDTH).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        PageTitle(title, onBack)
        content()
    }
}

@Composable
internal fun PageTitle(title: String, onBack: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (onBack != null) Box(
            Modifier.size(TOUCH).clip(CircleShape).clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = "رجوع" },
            contentAlignment = Alignment.Center,
        ) { PhoneIcon(Icon.BACK, Gold) }
        Text(title, Modifier.semantics { heading() }, color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun PhoneNote(text: String, modifier: Modifier = Modifier, color: Color = Soft.copy(alpha = .8f)) =
    Text(text, modifier, color = color, fontSize = 15.sp, lineHeight = 24.sp)

@Composable
internal fun PhoneButton(text: String, modifier: Modifier = Modifier, primary: Boolean = true, icon: Icon? = null, onClick: () -> Unit) {
    val ink = if (primary) Bg else Soft
    Row(
        modifier.heightIn(min = TOUCH).clip(controlShape).background(if (primary) Gold else Focus)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) PhoneIcon(icon, ink)
        Text(text, color = ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

/** One of a few choices. */
@Composable
internal fun Choice(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.heightIn(min = TOUCH).clip(controlShape).background(if (selected) Gold else Focus.copy(alpha = .55f))
            .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Bg else Soft, fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

/** A row that opens something. */
@Composable
internal fun LinkRow(label: String, value: String = "", onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = TOUCH).clip(controlShape).clickable(role = Role.Button, onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f), color = Soft, fontSize = 17.sp)
        if (value.isNotEmpty()) Text(value, color = Gold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        PhoneIcon(Icon.OPEN, Gold.copy(alpha = .8f), 16.dp)
    }
}

@Composable
internal fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = TOUCH).clip(controlShape).toggleable(checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(label, Modifier.weight(1f), color = Soft, fontSize = 17.sp)
        val track = if (checked) Gold else Soft.copy(alpha = .3f)
        val thumb = if (checked) Bg else CardBg
        Canvas(Modifier.size(46.dp, 26.dp)) {
            drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
            val r = size.height / 2
            drawCircle(thumb, r - 3.dp.toPx(), Offset(if (checked) r else size.width - r, r)) // on is to the left, where Arabic ends
        }
    }
}

/** Minus, the value, plus. Holding a button goes on changing it. [below]: a second line under the label. */
@Composable
internal fun StepRow(label: String, value: String, onDec: () -> Unit, onInc: () -> Unit, below: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Column(Modifier.weight(1f)) {
            Text(label, color = Soft, fontSize = 17.sp)
            below?.invoke()
        }
        StepButton(Icon.MINUS, "إنقاص $label", onDec)
        Text(value, Modifier.widthIn(min = 84.dp), color = Gold, fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        StepButton(Icon.PLUS, "زيادة $label", onInc)
    }
}

@Composable
private fun StepButton(icon: Icon, description: String, onStep: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val step by rememberUpdatedState(onStep)
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(pressed) {
        if (!pressed) return@LaunchedEffect
        held = false
        delay(450)
        held = true
        while (true) {
            step()
            delay(90)
        }
    }
    Box(
        Modifier.size(TOUCH).clip(CircleShape).background(Focus)
            // Letting go after holding is not another press.
            .clickable(source, LocalIndication.current, role = Role.Button) { if (held) held = false else step() }
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { PhoneIcon(icon, Gold, 18.dp) }
}

@Composable
internal fun PhoneField(value: String, placeholder: String, label: String, action: ImeAction = ImeAction.Done, onChange: (String) -> Unit) {
    val style = TextStyle(color = Soft, fontSize = 18.sp, fontFamily = AppFont)
    BasicTextField(
        value, onChange, Modifier.fillMaxWidth().semantics { contentDescription = label }, singleLine = true, textStyle = style,
        cursorBrush = SolidColor(Gold), keyboardOptions = KeyboardOptions(imeAction = action),
        decorationBox = { field ->
            Box(
                Modifier.fillMaxWidth().heightIn(min = TOUCH).background(Bg, controlShape).border(1.dp, Gold.copy(alpha = .5f), controlShape)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = Soft.copy(alpha = .6f)))
                field()
            }
        },
    )
}

internal enum class Icon { CLOCK, BOOK, SETTINGS, SCREEN, BACK, FORWARD, OPEN, PLUS, MINUS, PLACE }

/** Drawn here, so that no icon library is needed for ten shapes. The arrows are for a page read from right to left. */
@Composable
internal fun PhoneIcon(icon: Icon, color: Color, size: Dp = 24.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.width / 24f
        val pen = Stroke(2 * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(vararg points: Float, close: Boolean = false) {
            val path = Path()
            for (i in points.indices step 2) if (i == 0) path.moveTo(points[0] * u, points[1] * u) else path.lineTo(points[i] * u, points[i + 1] * u)
            if (close) path.close()
            drawPath(path, color, style = pen)
        }
        when (icon) {
            Icon.CLOCK -> {
                drawCircle(color, 9 * u, style = pen)
                line(12f, 7f, 12f, 12f, 15.5f, 14f)
            }
            Icon.BOOK -> {
                line(12f, 6f, 8f, 4.5f, 3f, 5f, 3f, 18.5f, 8f, 18f, 12f, 19.5f, 16f, 18f, 21f, 18.5f, 21f, 5f, 16f, 4.5f, close = true)
                line(12f, 6f, 12f, 19.5f)
            }
            Icon.SETTINGS -> listOf(6f to 16f, 12f to 8f, 18f to 14f).forEach { (y, knob) ->
                line(3f, y, knob - 2.5f, y)
                line(knob + 2.5f, y, 21f, y)
                drawCircle(color, 2.5f * u, Offset(knob * u, y * u), style = pen)
            }
            Icon.SCREEN -> {
                drawRoundRect(color, Offset(2.5f * u, 4.5f * u), Size(19 * u, 12.5f * u), CornerRadius(2 * u), style = pen)
                line(8f, 20.5f, 16f, 20.5f)
            }
            Icon.BACK -> line(9f, 5f, 16f, 12f, 9f, 19f)
            Icon.FORWARD, Icon.OPEN -> line(15f, 5f, 8f, 12f, 15f, 19f)
            Icon.PLUS -> { line(12f, 4f, 12f, 20f); line(4f, 12f, 20f, 12f) }
            Icon.MINUS -> line(4f, 12f, 20f, 12f)
            Icon.PLACE -> {
                val pin = Path().apply {
                    moveTo(12 * u, 21 * u)
                    cubicTo(5 * u, 14 * u, 5 * u, 10 * u, 5 * u, 9.5f * u)
                    cubicTo(5 * u, 1 * u, 19 * u, 1 * u, 19 * u, 9.5f * u)
                    cubicTo(19 * u, 10 * u, 19 * u, 14 * u, 12 * u, 21 * u)
                    close()
                }
                drawPath(pin, color, style = pen)
                drawCircle(color, 2.3f * u, Offset(12 * u, 9.5f * u), style = pen)
            }
        }
    }
}
