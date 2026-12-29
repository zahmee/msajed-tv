package com.msajed.tv.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.content.ActivityNotFoundException
import androidx.core.net.toUri
import android.provider.Settings
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import androidx.tv.material3.Text
import com.msajed.tv.data.Cities
import com.msajed.tv.data.DetectResult
import com.msajed.tv.data.LocationDetector
import com.msajed.tv.domain.CoordinateInput
import com.msajed.tv.domain.Geo
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.DisplayStyle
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
    saving: Boolean = false,
    storageError: String? = null,
) {
    var c by remember { mutableStateOf(initial) }
    val f = remember(c.useArabicDigits) { Formatters(c.useArabicDigits) }
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocus() }

    val context = LocalContext.current
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var startupError by remember { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(Unit) {
        overlayGranted = Settings.canDrawOverlays(context)
        onPauseOrDispose { }
    }
    val scope = rememberCoroutineScope()
    var detecting by remember { mutableStateOf(false) }
    var locStatus by remember { mutableStateOf<String?>(null) }
    // null until the editor is first opened; when it closes, focus returns to the coordinates row.
    var coordsEditor by remember { mutableStateOf<Boolean?>(null) }
    val coordsRow = remember { FocusRequester() }
    LaunchedEffect(coordsEditor) { if (coordsEditor == false) coordsRow.requestFocus() }
    // Typed coordinates; an empty field means "keep the current value" (shown faded).
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var saveError by remember { mutableStateOf<String?>(null) }
    var confirmLeave by remember { mutableStateOf(false) }

    fun typedCoords(lat: String, lng: String): CoordinateInput? =
        if (lat.isBlank() && lng.isBlank()) null
        else Geo.parseCoordinates(lat.ifBlank { coord(c.latitude) }, lng.ifBlank { coord(c.longitude) })

    /** Valid input goes straight into the draft — there is no separate "apply" step to forget. */
    fun typeCoords(lat: String, lng: String) {
        latText = lat
        lngText = lng
        locStatus = null
        saveError = null
        val r = typedCoords(lat, lng)
        if (r is CoordinateInput.Valid && (r.latitude != c.latitude || r.longitude != c.longitude)) {
            c = c.copy(cityName = "", latitude = r.latitude, longitude = r.longitude)
        }
    }

    val coordsError = if (coordsEditor != true) null else when (typedCoords(latText, lngText)) {
        CoordinateInput.Invalid -> "اكتب رقمين، مثل: ${coordinatePair(21.5433, 39.1728)}"
        CoordinateInput.OutsideSaudi -> "هذه الإحداثيات خارج المملكة، تأكد من الرقمين"
        else -> null
    }

    fun save() {
        if (saving) return
        if (coordsError != null) {
            saveError = "صحّح الإحداثيات في قسم موقع المسجد أولاً"
            return
        }
        onSave(c)
    }

    BackHandler(enabled = onCancel != null || saving) {
        if (!saving) { if (c != initial) confirmLeave = true else onCancel?.invoke() }
    }

    fun detectLocation() {
        if (detecting) return
        detecting = true
        locStatus = "جارٍ تحديد الموقع، وقد يستغرق حتى ١٥ ثانية"
        scope.launch {
            try {
                locStatus = when (val r = LocationDetector.detect(context)) {
                    is DetectResult.Found -> when (val v = Geo.check(r.latitude, r.longitude)) {
                        is CoordinateInput.Valid -> {
                            c = c.copy(cityName = "", latitude = v.latitude, longitude = v.longitude)
                            latText = ""
                            lngText = ""
                            val (city, km) = Cities.nearest(v.latitude, v.longitude)
                            "تم تحديد الموقع: قرب ${city.name} (${f.number(km.roundToInt())} كم). اضغط حفظ لاعتماده"
                        }
                        else -> "الموقع المكتشف خارج المملكة، فلم يُستخدم"
                    }
                    DetectResult.NoPermission ->
                        "لم يُسمح للتطبيق بالوصول إلى الموقع، ويمكن السماح من إعدادات الجهاز ثم التطبيقات"
                    DetectResult.LocationOff -> "خدمة الموقع متوقفة في إعدادات الجهاز"
                    DetectResult.Unavailable ->
                        "تعذّر تحديد الموقع، ويحتاج غالباً اتصالاً بالإنترنت. اختر المدينة أو أدخل الإحداثيات"
                }
            } finally {
                detecting = false
            }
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
    DisplayTheme(c.displayStyle) {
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
                    onDec = { c = c.withCity(-1); locStatus = null; latText = ""; lngText = "" },
                    onInc = { c = c.withCity(+1); locStatus = null; latText = ""; lngText = "" },
                    modifier = Modifier.focusRequester(first))
                ActionRow("تحديد الموقع تلقائياً", if (detecting) "انتظر…" else "اضغط موافق") {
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
                    CoordinatesEditor(
                        latText, lngText,
                        latPlaceholder = coord(c.latitude), lngPlaceholder = coord(c.longitude),
                        error = coordsError,
                        onLat = { typeCoords(it, lngText) },
                        onLng = { typeCoords(latText, it) },
                        onDone = {
                            if (coordsError == null) {
                                coordsEditor = false
                                latText = ""
                                lngText = ""
                            }
                        },
                    )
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
                ActionRow("صلاحية التشغيل بعد إعادة التشغيل", if (overlayGranted) "ممنوحة" else "تحتاج تفعيل") {
                    try {
                        context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()))
                    } catch (_: ActivityNotFoundException) {
                        startupError = "هذا الجهاز لا يعرض صفحة الصلاحية. استخدم أداة التثبيت المرفقة، ثم اختبر فصل الكهرباء وإعادتها."
                    } catch (_: SecurityException) {
                        startupError = "الجهاز منع فتح صفحة الصلاحية. استخدم أداة التثبيت المرفقة."
                    }
                }
                Text("يلزم اختبار بدء التشغيل على الجهاز الفعلي. بعد انقطاع الكهرباء تعود المواقيت وحدها إذا حافظت الساعة على وقتها، وإلا طُلب تأكيدها.", color = Soft.copy(alpha = .75f), fontSize = 17.sp)
                startupError?.let { Text(it, color = Gold, fontSize = 18.sp) }
                StepperRow("تصميم الواجهة", c.displayStyle.arabic,
                    onDec = { c = c.copy(displayStyle = DisplayStyle.entries[(c.displayStyle.ordinal - 1).mod(DisplayStyle.entries.size)]) },
                    onInc = { c = c.copy(displayStyle = DisplayStyle.entries[(c.displayStyle.ordinal + 1).mod(DisplayStyle.entries.size)]) })
                Text(c.displayStyle.description, color = Soft, fontSize = 18.sp)
                StylePreview(c.displayStyle)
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
                saveError?.let { Text(it, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                storageError?.let { Text(it, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ActionButton(if (saving) "جارٍ الحفظ…" else "حفظ", primary = true) { save() }
                    if (onCancel != null) ActionButton("إلغاء", primary = false) { if (!saving) onCancel() }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (confirmLeave) {
        LeaveDialog(
            onSave = { confirmLeave = false; save() },
            onDiscard = { confirmLeave = false; onCancel?.invoke() },
            onStay = { confirmLeave = false },
        )
    }
    if (saving) {
        Dialog(onDismissRequest = {}) {
            Box(Modifier.background(Bg, rowShape).padding(32.dp)) {
                Text("جارٍ حفظ الإعدادات…", color = Soft, fontSize = 26.sp)
            }
        }
    }
    }
}

/** BACK with unsaved changes: the Save button is far down the list, so offer it here. */
@Composable
private fun LeaveDialog(onSave: () -> Unit, onDiscard: () -> Unit, onStay: () -> Unit) {
    Dialog(onDismissRequest = onStay, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        Column(
            Modifier
                .background(Bg, rowShape)
                .border(2.dp, Gold, rowShape)
                .padding(horizontal = 40.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("لم تُحفظ التغييرات", color = Gold, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text("هل تريد حفظها قبل الخروج؟", color = Soft, fontSize = 22.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ActionButton("حفظ", primary = true, modifier = Modifier.focusRequester(focus), onClick = onSave)
                ActionButton("خروج بدون حفظ", primary = false, onClick = onDiscard)
                ActionButton("متابعة التعديل", primary = false, onClick = onStay)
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
private fun coordinatePair(lat: Double, lng: Double): String =
    BidiFormatter.getInstance(true).unicodeWrap("${coord(lat)}, ${coord(lng)}", TextDirectionHeuristicsCompat.LTR)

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

/**
 * Inline editor opened from the coordinates row. Stateless: the screen applies valid input to
 * the draft as it is typed. Fields start empty with the current value faded, so typing replaces
 * it without deleting first. "تم" or BACK closes it.
 */
@Composable
private fun CoordinatesEditor(
    latText: String,
    lngText: String,
    latPlaceholder: String,
    lngPlaceholder: String,
    error: String?,
    onLat: (String) -> Unit,
    onLng: (String) -> Unit,
    onDone: () -> Unit,
) {
    val firstField = remember { FocusRequester() }
    LaunchedEffect(Unit) { firstField.requestFocus() }
    BackHandler(onBack = onDone)

    Column(
        Modifier
            .fillMaxWidth()
            .border(2.dp, Gold.copy(alpha = .5f), rowShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "من خرائط جوجل في الجوال: اضغط مطوّلاً على موقع المسجد فيظهر رقمان، " +
                "الأول خط العرض والثاني خط الطول. يُعتمد الموقع عند الضغط على حفظ.",
            color = Soft.copy(alpha = .75f), fontSize = 18.sp, lineHeight = 28.sp,
        )
        TextRow("خط العرض", latText, onLat,
            modifier = Modifier.focusRequester(firstField), numeric = true,
            imeAction = ImeAction.Next, placeholder = latPlaceholder)
        TextRow("خط الطول", lngText, onLng, numeric = true,
            imeAction = ImeAction.Done, placeholder = lngPlaceholder)
        error?.let { Text(it, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        ActionButton("تم", primary = true, onClick = onDone)
    }
}

@Composable
internal fun ActionButton(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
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
