package com.msajed.tv.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Text
import com.msajed.tv.data.Cities
import com.msajed.tv.data.DetectResult
import com.msajed.tv.data.LocationDetector
import com.msajed.tv.domain.CoordinateInput
import com.msajed.tv.domain.Geo
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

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

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detecting by remember { mutableStateOf(false) }
    var locStatus by remember { mutableStateOf<String?>(null) }
    // null until the editor is first opened; when it closes, focus returns to the coordinates row.
    var coordsEditor by remember { mutableStateOf<Boolean?>(null) }
    val coordsRow = remember { FocusRequester() }
    LaunchedEffect(coordsEditor) { if (coordsEditor == false) coordsRow.requestFocus() }

    fun detectLocation() {
        if (detecting) return
        detecting = true
        locStatus = null
        scope.launch {
            locStatus = when (val r = LocationDetector.detect(context)) {
                is DetectResult.Found -> when (val v = Geo.check(r.latitude, r.longitude)) {
                    is CoordinateInput.Valid -> {
                        c = c.copy(cityName = "", latitude = v.latitude, longitude = v.longitude)
                        val (city, km) = Cities.nearest(v.latitude, v.longitude)
                        "تم تحديد الموقع: قرب ${city.name} (${f.number(km.roundToInt())} كم)"
                    }
                    else -> "الموقع المكتشف خارج المملكة، فلم يُستخدم"
                }
                DetectResult.NoPermission ->
                    "لم يُسمح للتطبيق بالوصول إلى الموقع، ويمكن السماح من إعدادات الجهاز ثم التطبيقات"
                DetectResult.LocationOff -> "خدمة الموقع متوقفة في إعدادات الجهاز"
                DetectResult.Unavailable ->
                    "تعذّر تحديد الموقع، ويحتاج غالباً اتصالاً بالإنترنت. اختر المدينة أو أدخل الإحداثيات"
            }
            detecting = false
        }
    }
    // Denied → detect() reports NoPermission.
    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        detectLocation()
    }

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

                TextRow("اسم المسجد", c.mosqueName, { c = c.copy(mosqueName = it.take(60)) })

                Section("موقع المسجد")
                // Initial focus on the city row so the on-screen keyboard doesn't pop up on entry.
                StepperRow("المدينة", c.cityName.ifEmpty { "موقع مخصص" },
                    onDec = { c = c.withCity(-1); locStatus = null },
                    onInc = { c = c.withCity(+1); locStatus = null },
                    modifier = Modifier.focusRequester(first))
                ActionRow("تحديد الموقع تلقائياً", if (detecting) "جارٍ التحديد…" else "اضغط موافق") {
                    val perm = Manifest.permission.ACCESS_COARSE_LOCATION
                    if (ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED) {
                        detectLocation()
                    } else {
                        askLocation.launch(perm)
                    }
                }
                ActionRow("الإحداثيات", coordinatePair(c.latitude, c.longitude),
                    modifier = Modifier.focusRequester(coordsRow)) { coordsEditor = true }
                if (coordsEditor == true) {
                    CoordinatesEditor(c.latitude, c.longitude,
                        onApply = { lat, lng ->
                            c = c.copy(cityName = "", latitude = lat, longitude = lng)
                            locStatus = null
                            coordsEditor = false
                        },
                        onCancel = { coordsEditor = false })
                }
                val nearest = remember(c.latitude, c.longitude) { Cities.nearest(c.latitude, c.longitude) }
                val note = locStatus ?: if (c.cityName.isEmpty()) {
                    "أقرب مدينة: ${nearest.first.name} (${f.number(nearest.second.roundToInt())} كم)"
                } else null
                if (note != null) Text(note, color = Soft.copy(alpha = .75f), fontSize = 18.sp)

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
    val i = list.indexOfFirst { it.name == cityName }
    // From custom coordinates, the first press snaps to the nearest city.
    val city = if (i < 0) Cities.nearest(latitude, longitude).first else list[(i + step).mod(list.size)]
    return copy(cityName = city.name, latitude = city.latitude, longitude = city.longitude)
}

private fun coord(x: Double) = "%.4f".format(Locale.ROOT, x)

/** Latitude first, as Google Maps shows it; the LTR isolate keeps that order inside RTL text. */
private fun coordinatePair(lat: Double, lng: Double) = "⁦${coord(lat)}, ${coord(lng)}⁩"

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

/** [modifier] goes on the text field itself, so a FocusRequester targets the input. */
@Composable
private fun TextRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    imeAction: ImeAction = ImeAction.Default,
    placeholder: String? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val style = TextStyle(color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (focused) Focus else CardBg, rowShape)
            .border(2.dp, if (focused) Gold else Color.Transparent, rowShape)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = Soft, fontSize = 24.sp)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Unspecified,
                imeAction = imeAction,
            ),
            textStyle = style,
            cursorBrush = SolidColor(Gold),
            decorationBox = { field ->
                Box {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = style.copy(color = Gold.copy(alpha = .35f)))
                    }
                    field()
                }
            },
            modifier = modifier
                .widthIn(min = 300.dp, max = 600.dp)
                .onFocusChanged { focused = it.isFocused },
        )
    }
}

@Composable
private fun ActionRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Row(
        modifier
            .fillMaxWidth()
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .background(if (focused) Focus else CardBg, rowShape)
            .border(2.dp, if (focused) Gold else Color.Transparent, rowShape)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = Soft, fontSize = 24.sp)
        Text(value, color = if (focused) Gold else Soft, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

/** Inline editor opened from the coordinates row; validated on "تطبيق", BACK closes it. */
@Composable
private fun CoordinatesEditor(
    lat: Double,
    lng: Double,
    onApply: (Double, Double) -> Unit,
    onCancel: () -> Unit,
) {
    // Start empty (current value shown faded) so typing replaces it without deleting first.
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val firstField = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstField.requestFocus() }
    BackHandler(onBack = onCancel)

    Column(
        Modifier
            .fillMaxWidth()
            .border(2.dp, Gold.copy(alpha = .5f), rowShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "من خرائط جوجل في الجوال: اضغط مطوّلاً على موقع المسجد فيظهر رقمان، " +
                "الأول خط العرض والثاني خط الطول.",
            color = Soft.copy(alpha = .75f), fontSize = 18.sp, lineHeight = 28.sp,
        )
        TextRow("خط العرض", latText, { latText = it; error = null },
            modifier = Modifier.focusRequester(firstField), numeric = true,
            imeAction = ImeAction.Next, placeholder = coord(lat))
        TextRow("خط الطول", lngText, { lngText = it; error = null }, numeric = true,
            imeAction = ImeAction.Done, placeholder = coord(lng))
        error?.let { Text(it, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ActionButton("تطبيق", primary = true) {
                when (val r = Geo.parseCoordinates(latText, lngText)) {
                    is CoordinateInput.Valid -> onApply(r.latitude, r.longitude)
                    CoordinateInput.Invalid ->
                        error = "اكتب رقمين، مثل: ${coordinatePair(21.5433, 39.1728)}"
                    CoordinateInput.OutsideSaudi ->
                        error = "هذه الإحداثيات خارج المملكة، تأكد من الرقمين"
                }
            }
            ActionButton("إلغاء", primary = false, onClick = onCancel)
        }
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
