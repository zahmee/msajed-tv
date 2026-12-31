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
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import androidx.tv.material3.Text
import com.msajed.tv.data.Content
import com.msajed.tv.data.DetectResult
import com.msajed.tv.data.LocationDetector
import com.msajed.tv.data.PlacesSource
import com.msajed.tv.domain.CoordinateInput
import com.msajed.tv.domain.Geo
import com.msajed.tv.domain.HeaderText
import com.msajed.tv.domain.HijriMonth
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Places
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.PrayerCalculator
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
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
    today: LocalDate = LocalDate.now(initial.zoneId),
) {
    var c by remember { mutableStateOf(initial) }
    val f = remember(c.useArabicDigits, c.hijriOffsetDays, c.monthCorrections) { Formatters(c.useArabicDigits, c.hijri) }
    var tab by remember { mutableStateOf(SettingsTab.MOSQUE) }
    val tabFocus = remember { SettingsTab.entries.associateWith { FocusRequester() } }
    LaunchedEffect(Unit) { tabFocus.getValue(tab).requestFocus() }
    var inContent by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val places by produceState<Places?>(null) { value = PlacesSource.load(context) }
    var picking by remember { mutableStateOf<Boolean?>(null) }
    val placeRow = remember { FocusRequester() }
    LaunchedEffect(picking) { if (picking == false) placeRow.requestFocus() }
    var detecting by remember { mutableStateOf(false) }
    var locStatus by remember { mutableStateOf<String?>(null) }
    // null until the editor is first opened; when it closes, focus returns to the coordinates row.
    var coordsEditor by remember { mutableStateOf<Boolean?>(null) }
    val coordsRow = remember { FocusRequester() }
    LaunchedEffect(coordsEditor) { if (coordsEditor == false) coordsRow.requestFocus() }
    // Typed coordinates; an empty field means "keep the current value" (shown faded).
    var latText by remember { mutableStateOf("") }
    var lngText by remember { mutableStateOf("") }
    var monthNote by remember { mutableStateOf<String?>(null) }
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
            val name = places?.nameAt(r.latitude, r.longitude, precise = true)?.label.orEmpty()
            c = c.copy(cityName = name, latitude = r.latitude, longitude = r.longitude)
        }
    }

    // Kept while another tab is open: a wrong number must stop the save, not disappear.
    val coordsError = when (typedCoords(latText, lngText)) {
        CoordinateInput.Invalid -> "اكتب رقمين، مثل: ${coordinatePair(21.5433, 39.1728)}"
        CoordinateInput.OutsideSaudi -> "هذه الإحداثيات خارج المملكة، تأكد من الرقمين"
        else -> null
    }

    fun save() {
        if (saving) return
        if (coordsError != null) {
            saveError = "صحّح الإحداثيات أولاً"
            tab = SettingsTab.MOSQUE
            coordsEditor = true
            return
        }
        onSave(c.copy(announcements = c.announcements.filter { it.text.isNotBlank() }))
    }

    fun openTab(t: SettingsTab) {
        if (t == tab) return
        tab = t
        monthNote = null
        coordsEditor = null // open, it would take the focus on coming back to its tab
        if (coordsError == null) {
            latText = ""
            lngText = ""
        }
    }

    BackHandler(enabled = onCancel != null || saving) {
        if (!saving) { if (c != initial || coordsError != null) confirmLeave = true else onCancel?.invoke() }
    }
    // From inside a tab BACK first returns to the tabs, so no list has to be climbed row by row.
    BackHandler(enabled = inContent && !saving) { tabFocus.getValue(tab).requestFocus() }

    fun detectLocation() {
        if (detecting) return
        detecting = true
        locStatus = "جارٍ تحديد الموقع، وقد يستغرق حتى ١٥ ثانية"
        scope.launch {
            try {
                locStatus = when (val r = LocationDetector.detect(context)) {
                    is DetectResult.Found -> when (val v = Geo.check(r.latitude, r.longitude)) {
                        is CoordinateInput.Valid -> {
                            val name = PlacesSource.load(context).nameAt(v.latitude, v.longitude, precise = false)?.label.orEmpty()
                            c = c.copy(cityName = name, latitude = v.latitude, longitude = v.longitude)
                            latText = ""
                            lngText = ""
                            "تم تحديد الموقع${if (name.isEmpty()) "" else ": $name"}. الدقة نحو كيلومترين، وتكفي للمواقيت. اضغط حفظ لاعتماده"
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

    fun signed(n: Int, unit: String) = when {
        n == 0 -> "بدون"
        n > 0 -> "+${f.number(n)} $unit"
        else -> "-${f.number(-n)} $unit"
    }

    // Compose's TV default keeps the focused row 30% down the screen, which pushes the title off
    // the top; scroll only as far as needed instead.
    DisplayTheme(c.displayStyle) {
    val density = LocalDensity.current
    val edgeScroll = remember(density) { EdgeScroll(with(density) { 14.dp.toPx() }) }
    CompositionLocalProvider(LocalBringIntoViewSpec provides edgeScroll) {
        // A long press on OK opens this screen; the rest of that press must not click the first row.
        var okFresh by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxSize().background(Bg).onPreviewKeyEvent { e ->
            if (e.key != Key.DirectionCenter && e.key != Key.Enter) return@onPreviewKeyEvent false
            if (e.type == KeyEventType.KeyDown && e.nativeKeyEvent.repeatCount == 0) okFresh = true
            !okFresh
        }, contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 1100.dp).fillMaxSize().padding(horizontal = 40.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("إعدادات شاشة المسجد", color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("يمين ويسار لتغيير القيمة، ورجوع للعودة إلى التبويبات", color = Soft.copy(alpha = .7f), fontSize = 17.sp)
                }
                Row(
                    // Coming up from a wide row lands on the open tab, not on the one above its middle.
                    Modifier.focusProperties { onEnter = { tabFocus.getValue(tab).requestFocus() } }.focusGroup(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SettingsTab.entries.forEach { t ->
                        TabItem(t.arabic, selected = t == tab, modifier = Modifier.weight(1f)
                            .focusRequester(tabFocus.getValue(t))
                            .onFocusChanged { if (it.isFocused) openTab(t) })
                    }
                }
                if (tab == SettingsTab.DATE || tab == SettingsTab.TEXT) HeaderPreview(c, today)
                key(tab) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().onFocusChanged { inContent = it.hasFocus }
                            .focusGroup().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (tab) {
                            SettingsTab.MOSQUE -> {
                                EditRow("اسم المسجد", c.mosqueName, { c = c.copy(mosqueName = it.take(60)) })
                                ActionRow("المدينة أو الحي", c.cityName.ifEmpty { "اختر من القائمة" },
                                    modifier = Modifier.focusRequester(placeRow)) { if (places != null) picking = true }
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
                                            } else tabFocus.getValue(tab).requestFocus() // kept as typed; saving will ask for it
                                        },
                                    )
                                }
                                EditRow("الاسم الظاهر على الشاشة", c.cityName, { c = c.copy(cityName = it.take(40)) })
                                val nearest = remember(places, c.latitude, c.longitude) { places?.nearestMain(c.latitude, c.longitude) }
                                val note = locStatus ?: nearest?.let { (town, km) ->
                                    if (km < 1) "الإحداثيات في وسط ${town.name}. إحداثيات المسجد نفسه أدق"
                                    else "أقرب مدينة للإحداثيات: ${town.name} (${f.number(km.roundToInt())} كم)"
                                }
                                if (note != null) Hint(note)
                            }
                            SettingsTab.IQAMA -> {
                                Hint("زر موافق يبدّل بين دقائق بعد الأذان وساعة ثابتة كل يوم")
                                val day = remember(today, c) { PrayerCalculator.compute(today, c) }
                                Prayer.entries.forEach { p ->
                                    val fixed = c.iqamaFixed[p]
                                    StepperRow("إقامة ${p.arabic}",
                                        if (fixed == null) "بعد الأذان بـ ${f.minutes(c.iqamaOf(p), "دقيقتين")}" else "الساعة ${f.timeOfDay(fixed)}",
                                        onDec = { c = c.withIqama(p, -1) }, onInc = { c = c.withIqama(p, +1) },
                                        onOk = { c = c.toggleFixedIqama(p, day.adhanOf(p).toLocalTime()) })
                                    if (fixed != null && !fixed.isAfter(day.adhanOf(p).toLocalTime())) {
                                        Text("أذان ${p.arabic} اليوم ${f.timeOfDay(day.adhanOf(p).toLocalTime())}، أي بعد الساعة المختارة. " +
                                            "في مثل هذا اليوم تُحسب الإقامة بعد الأذان بـ ${f.minutes(c.iqamaOf(p), "دقيقتين")}",
                                            color = Gold, fontSize = 18.sp)
                                    }
                                }
                                StepperRow("مدة الخطبة يوم الجمعة", f.minutes(c.jumuahMinutes),
                                    onDec = { c = c.copy(jumuahMinutes = (c.jumuahMinutes - 1).coerceIn(10, 90)) },
                                    onInc = { c = c.copy(jumuahMinutes = (c.jumuahMinutes + 1).coerceIn(10, 90)) })
                                fun toggleChime() {
                                    c = c.copy(phoneChime = !c.phoneChime)
                                    if (c.phoneChime) scope.launch { playChime() } // heard at once, with the volume it will have
                                }
                                StepperRow("تنبيه صوتي لإغلاق الجوال", if (c.phoneChime) "قبل الإقامة بدقيقة" else "إيقاف",
                                    onDec = ::toggleChime, onInc = ::toggleChime)
                            }
                            SettingsTab.SCREENS -> {
                                StepperRow("الأدعية قبل الأذان", f.minutes(c.preAdhanMinutes),
                                    onDec = { c = c.copy(preAdhanMinutes = (c.preAdhanMinutes - 1).coerceIn(0, 30)) },
                                    onInc = { c = c.copy(preAdhanMinutes = (c.preAdhanMinutes + 1).coerceIn(0, 30)) })
                                Hint("مدة شاشة الصلاة بعد الإقامة")
                                Prayer.entries.forEach { p ->
                                    StepperRow("صلاة ${p.arabic}", f.minutes(c.prayerMinutesOf(p)),
                                        onDec = { c = c.withPrayerMinutes(p, -1) }, onInc = { c = c.withPrayerMinutes(p, +1) })
                                }
                                StepperRow("صلاة الجمعة بعد الخطبة", f.minutes(c.jumuahPrayerMinutes),
                                    onDec = { c = c.copy(jumuahPrayerMinutes = (c.jumuahPrayerMinutes - 1).coerceIn(5, 60)) },
                                    onInc = { c = c.copy(jumuahPrayerMinutes = (c.jumuahPrayerMinutes + 1).coerceIn(5, 60)) })
                                Hint("الأذكار كاملة تحتاج ${f.minutes(Content.afterPrayerMinutes)}")
                                StepperRow("أذكار بعد الصلاة",
                                    if (c.postPrayerAdhkarMinutes == 0) "إيقاف" else f.minutes(c.postPrayerAdhkarMinutes),
                                    onDec = { c = c.copy(postPrayerAdhkarMinutes = (c.postPrayerAdhkarMinutes - 1).coerceIn(0, 30)) },
                                    // Turned on, it starts long enough for every text to appear.
                                    onInc = { c = c.copy(postPrayerAdhkarMinutes = if (c.postPrayerAdhkarMinutes == 0) Content.afterPrayerMinutes
                                        else (c.postPrayerAdhkarMinutes + 1).coerceIn(0, 30)) })
                                Hint("أذكار الصباح بعد صلاة الفجر، والمساء بعد صلاة العصر، وتحتاج كاملة ${f.minutes(Content.dayAdhkarMinutes)}")
                                StepperRow("أذكار الصباح والمساء",
                                    if (c.dayAdhkarMinutes == 0) "إيقاف" else f.minutes(c.dayAdhkarMinutes),
                                    onDec = { c = c.copy(dayAdhkarMinutes = (c.dayAdhkarMinutes - 1).coerceIn(0, 60)) },
                                    onInc = { c = c.copy(dayAdhkarMinutes = if (c.dayAdhkarMinutes == 0) Content.dayAdhkarMinutes
                                        else (c.dayAdhkarMinutes + 1).coerceIn(0, 60)) })
                                Hint("التعتيم شاشة سوداء بساعة خافتة تتنقل وقت خلو المسجد، وتعود الشاشة قبل الأذان بساعة. تعتيم الصباح لا يعمل يوم الجمعة ولا العيد")
                                StepperRow("تعتيم الشاشة ليلاً",
                                    if (c.nightRestMinutes == 0) "إيقاف" else "بعد أذان العشاء بـ ${f.minutes(c.nightRestMinutes)}",
                                    onDec = { c = c.copy(nightRestMinutes = if (c.nightRestMinutes <= 30) 0 else c.nightRestMinutes - 15) },
                                    onInc = { c = c.copy(nightRestMinutes = if (c.nightRestMinutes == 0) 90 else (c.nightRestMinutes + 15).coerceAtMost(240)) })
                                StepperRow("تعتيم الشاشة صباحاً",
                                    if (c.morningRestMinutes == 0) "إيقاف" else "بعد الشروق بـ ${f.minutes(c.morningRestMinutes)}",
                                    onDec = { c = c.copy(morningRestMinutes = if (c.morningRestMinutes <= 15) 0 else c.morningRestMinutes - 15) },
                                    onInc = { c = c.copy(morningRestMinutes = if (c.morningRestMinutes == 0) 30 else (c.morningRestMinutes + 15).coerceAtMost(180)) })
                                ToggleRow("الصلاة القادمة في شاشة التعتيم", c.restShowsNext) { c = c.copy(restShowsNext = it) }
                                ToggleRow("التاريخ في شاشة التعتيم", c.restShowsDate) { c = c.copy(restShowsDate = it) }
                            }
                            SettingsTab.ADS -> {
                                AnnouncementSettings(c.announcements, today, c.hijri, f) { c = c.copy(announcements = it) }
                                Hint("تذكير تلقائي في الشريط: الصيام من عصر اليوم السابق، والعيد من آخر رمضان ومن يوم عرفة")
                                StepperRow("تذكير بصيام الغد", if (c.fastingReminders) "يظهر" else "إيقاف",
                                    onDec = { c = c.copy(fastingReminders = !c.fastingReminders) },
                                    onInc = { c = c.copy(fastingReminders = !c.fastingReminders) })
                                StepperRow("صلاة العيد في هذا المسجد",
                                    if (c.eidPrayerMinutes == 0) "إيقاف" else "بعد الشروق بـ ${f.minutes(c.eidPrayerMinutes, "دقيقتين")}",
                                    onDec = { c = c.copy(eidPrayerMinutes = if (c.eidPrayerMinutes <= 5) 0 else c.eidPrayerMinutes - 1) },
                                    onInc = { c = c.copy(eidPrayerMinutes = if (c.eidPrayerMinutes == 0) 15 else (c.eidPrayerMinutes + 1).coerceAtMost(90)) })
                                StepperRow("وقت الضحى ومنتصف الليل وثلثه الأخير", if (c.extraTimes) "يظهر" else "إيقاف",
                                    onDec = { c = c.copy(extraTimes = !c.extraTimes) }, onInc = { c = c.copy(extraTimes = !c.extraTimes) })
                                SlideSettings(c, f) { c = it }
                            }
                            SettingsTab.LOOK -> {
                                StepperRow("تصميم الواجهة", c.displayStyle.arabic,
                                    onDec = { c = c.copy(displayStyle = c.displayStyle.step(-1)) },
                                    onInc = { c = c.copy(displayStyle = c.displayStyle.step(+1)) })
                                StepperRow("شكل الأرقام", if (c.useArabicDigits) "عربية ١٢٣" else "إنجليزية 123",
                                    onDec = { c = c.copy(useArabicDigits = !c.useArabicDigits) },
                                    onInc = { c = c.copy(useArabicDigits = !c.useArabicDigits) })
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                    StylePreview(c, Modifier.width(345.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(c.displayStyle.description, color = Soft, fontSize = 20.sp)
                                        Hint("معاينة بأوقات توضيحية")
                                    }
                                }
                                // Under the preview, so that it is still in sight while they are changed.
                                ToggleRow("شريط الوقت المتبقي للأذان", c.approachBar) { c = c.copy(approachBar = it) }
                                ToggleRow("تحريك خفيف يحمي الشاشة من الاحتراق", c.pixelShift, on = "مفعّل", off = "إيقاف") { c = c.copy(pixelShift = it) }
                            }
                            SettingsTab.DATE -> {
                                StepperRow("شكل التاريخ الهجري", f.hijri(today, c.hijriStyle),
                                    onDec = { c = c.copy(hijriStyle = c.hijriStyle.step(-1)) },
                                    onInc = { c = c.copy(hijriStyle = c.hijriStyle.step(+1)) })
                                StepperRow("شكل التاريخ الميلادي", f.gregorian(today, c.gregorianStyle),
                                    onDec = { c = c.copy(gregorianStyle = c.gregorianStyle.step(-1)) },
                                    onInc = { c = c.copy(gregorianStyle = c.gregorianStyle.step(+1)) })
                                Text(monthNote ?: "عند إعلان الرؤية: يمين لتأخير بداية الشهر يوماً، ويسار لتقديمها. الشهور التالية تتبع تقويم أم القرى",
                                    color = if (monthNote != null) Gold else Soft.copy(alpha = .75f), fontSize = 18.sp)
                                // The rows stay on the same two months while their starts are being moved.
                                val thisMonth = remember { initial.hijri.fromGregorian(today)?.yearMonth }
                                fun moveStart(m: HijriMonth, step: Int) {
                                    val days = (c.monthCorrections[m] ?: 0) + step
                                    if (days !in -1..1) return
                                    val moved = c.hijri.withMonthStart(m, days)
                                    if (moved != null) c = c.copy(monthCorrections = moved)
                                    monthNote = if (moved != null) null else
                                        "لا يمكن: سيصبح شهر ${m.previous().arabic} ${f.number(if (step > 0) 31 else 28)} يوماً"
                                }
                                listOfNotNull(thisMonth, thisMonth?.next()).forEach { m ->
                                    val start = c.hijri.monthStart(m) ?: return@forEach
                                    val moved = when (c.monthCorrections[m] ?: 0) { 1 -> " (بعد التقويم بيوم)"; -1 -> " (قبل التقويم بيوم)"; else -> "" }
                                    StepperRow("بداية ${m.arabic} ${f.number(m.year)}", f.dayMonth(start) + moved,
                                        onDec = { moveStart(m, -1) }, onInc = { moveStart(m, +1) })
                                }
                                StepperRow("تعديل كل الأيام", signed(c.hijriOffsetDays, "يوم"),
                                    onDec = { c = c.copy(hijriOffsetDays = (c.hijriOffsetDays - 1).coerceIn(-2, 2)) },
                                    onInc = { c = c.copy(hijriOffsetDays = (c.hijriOffsetDays + 1).coerceIn(-2, 2)) })
                            }
                            SettingsTab.TEXT -> HeaderText.entries.forEach { t ->
                                val percent = c.textPercent(t)
                                StepperRow("حجم ${t.arabic}", if (percent == 100) "الأصلي" else "${f.number(percent)}٪",
                                    onDec = { c = c.withTextPercent(t, -10) }, onInc = { c = c.withTextPercent(t, +10) })
                            }
                            SettingsTab.TIMES -> {
                                Hint("لمطابقة التقويم الرسمي عند وجود فرق دقائق")
                                Prayer.entries.forEach { p ->
                                    val adj = c.adjustments[p] ?: 0
                                    StepperRow("تعديل ${p.arabic}", signed(adj, if (adj in 3..10 || -adj in 3..10) "دقائق" else "دقيقة"),
                                        onDec = { c = c.withAdjustment(p, -1) }, onInc = { c = c.withAdjustment(p, +1) })
                                }
                            }
                            SettingsTab.SYSTEM -> SystemSettings(c, today, f) {
                                c = it
                                latText = "" // half-typed coordinates belong to the old settings
                                lngText = ""
                            }
                        }
                    }
                }
                val saveFocus = remember { FocusRequester() }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    // Coming down the list must land on Save; by position alone it could be Cancel.
                    Row(Modifier.focusProperties { onEnter = { saveFocus.requestFocus() } }.focusGroup(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ActionButton(if (saving) "جارٍ الحفظ…" else "حفظ", primary = true,
                            modifier = Modifier.focusRequester(saveFocus), compact = true) { save() }
                        if (onCancel != null) ActionButton("إلغاء", primary = false, compact = true) { if (!saving) onCancel() }
                    }
                    (saveError ?: storageError)?.let { Text(it, color = Gold, fontSize = 19.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }

    val list = places
    if (picking == true && list != null) {
        PlacePicker(list, start = list.nearestMain(c.latitude, c.longitude)?.first, f = f,
            onPick = {
                c = c.copy(cityName = it.label, latitude = it.latitude, longitude = it.longitude)
                locStatus = null
                latText = ""
                lngText = ""
                picking = false
            },
            onDismiss = { picking = false })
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

private enum class SettingsTab(val arabic: String) {
    MOSQUE("المسجد"),
    IQAMA("الإقامة"),
    SCREENS("الشاشات"),
    ADS("الإعلانات"),
    LOOK("المظهر"),
    DATE("التاريخ"),
    TEXT("الخط"),
    TIMES("المواقيت"),
    SYSTEM("النظام"),
}

/** Opens its section as soon as it gets the focus, so OK is never needed. */
@Composable
private fun TabItem(title: String, selected: Boolean, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Box(
        modifier
            .focusable(interactionSource = source)
            .background(if (focused) Gold else if (selected) Focus else CardBg, rowShape)
            .border(2.dp, if (selected) Gold else Color.Transparent, rowShape)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, color = if (focused) Bg else Soft, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, on: String = "يظهر", off: String = "مخفي", onChange: (Boolean) -> Unit) =
    StepperRow(label, if (value) on else off, onDec = { onChange(!value) }, onInc = { onChange(!value) })

@Composable
internal fun Hint(text: String) {
    Text(text, color = Soft.copy(alpha = .75f), fontSize = 18.sp)
}

/** BACK with unsaved changes: offer to save them here. */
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

/** Scrolls the focused row just into view, with room for the frame around a text field. */
private class EdgeScroll(private val margin: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = when {
        size + 2 * margin > containerSize -> super.calculateScrollDistance(offset, size, containerSize)
        offset < margin -> offset - margin
        offset + size + margin > containerSize -> offset + size + margin - containerSize
        else -> 0f
    }
}

private fun coord(x: Double) = "%.4f".format(Locale.ROOT, x)

/** Latitude first, as Google Maps shows it; the LTR isolate keeps that order inside RTL text. */
private fun coordinatePair(lat: Double, lng: Double): String =
    BidiFormatter.getInstance(true).unicodeWrap("${coord(lat)}, ${coord(lng)}", TextDirectionHeuristicsCompat.LTR)

/** One minute after the adhan, or five on the clock when the iqama is at a fixed time. */
internal fun MosqueConfig.withIqama(p: Prayer, step: Int): MosqueConfig {
    val fixed = iqamaFixed[p] ?: return copy(iqamaMinutes = iqamaMinutes + (p to (iqamaOf(p) + step).coerceIn(1, 60)))
    return copy(iqamaFixed = iqamaFixed + (p to fixed.plusMinutes(5L * step).coerceIn(MosqueConfig.fixedIqamaRange(p))))
}

/** Starts from today's iqama, rounded up to five minutes. The minutes are kept for switching back. */
internal fun MosqueConfig.toggleFixedIqama(p: Prayer, adhan: LocalTime): MosqueConfig {
    if (p in iqamaFixed) return copy(iqamaFixed = iqamaFixed - p)
    val minutes = (adhan.toSecondOfDay() / 60 + iqamaOf(p) + 4) / 5 * 5
    val time = LocalTime.of(minutes / 60 % 24, minutes % 60).coerceIn(MosqueConfig.fixedIqamaRange(p))
    return copy(iqamaFixed = iqamaFixed + (p to time))
}

private fun MosqueConfig.withPrayerMinutes(p: Prayer, step: Int) =
    copy(prayerMinutes = prayerMinutes + (p to (prayerMinutesOf(p) + step).coerceIn(5, 60)))


private inline fun <reified T : Enum<T>> T.step(by: Int): T = enumValues<T>().let { it[(ordinal + by).mod(it.size)] }

private fun MosqueConfig.withTextPercent(t: HeaderText, step: Int) =
    copy(textPercents = textPercents + (t to (textPercent(t) + step).coerceIn(MosqueConfig.TEXT_PERCENTS)))

internal fun MosqueConfig.withAdjustment(p: Prayer, step: Int) =
    copy(adjustments = adjustments + (p to ((adjustments[p] ?: 0) + step).coerceIn(-15, 15)))

internal val rowShape = RoundedCornerShape(14.dp)

@Composable
internal fun StepperRow(
    label: String,
    value: String,
    onDec: () -> Unit,
    onInc: () -> Unit,
    modifier: Modifier = Modifier,
    onOk: (() -> Unit)? = null,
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
                    Key.DirectionCenter, Key.Enter ->
                        if (onOk != null && e.nativeKeyEvent.repeatCount == 0) { onOk(); true } else false
                    else -> false
                }
            }
            .focusable()
            .background(if (focused) Focus else CardBg, rowShape)
            .border(2.dp, if (focused) Gold else Color.Transparent, rowShape)
            .padding(horizontal = 22.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, Modifier.weight(1f), color = Soft, fontSize = 22.sp)
        val choice = if (focused) "‹  $value  ›" else value
        Text(choice, color = if (focused) Gold else Soft, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

/** [modifier] goes on the text field itself, so a FocusRequester targets the input. */
@Composable
internal fun TextRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    imeAction: ImeAction = ImeAction.Default,
    placeholder: String? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val style = TextStyle(color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = AppFont)
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (focused) Focus else CardBg, rowShape)
            .border(2.dp, if (focused) Gold else Color.Transparent, rowShape)
            .padding(horizontal = 22.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = Soft, fontSize = 22.sp)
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

/** A plain row until pressed: a text field here would open the keyboard on the way down. */
@Composable
internal fun EditRow(
    label: String, value: String, onChange: (String) -> Unit, placeholder: String = "بدون اسم", editAtOnce: Boolean = false,
) {
    // false after BACK returns the focus to the row; null when the focus went elsewhere by itself.
    var editing by remember { mutableStateOf(if (editAtOnce) true else null) }
    val row = remember { FocusRequester() }
    LaunchedEffect(editing) { if (editing == false) row.requestFocus() }
    if (editing != true) {
        ActionRow(label, value.ifEmpty { placeholder }, modifier = Modifier.focusRequester(row)) { editing = true }
    } else {
        val field = remember { FocusRequester() }
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { field.requestFocus() }
        BackHandler { editing = false }
        TextRow(label, value, onChange,
            modifier = Modifier.focusRequester(field).onFocusChanged {
                if (it.isFocused) entered = true else if (entered && editing == true) editing = null
            },
            imeAction = ImeAction.Done, placeholder = placeholder)
    }
}

/** [longLabel]: the label is a sentence that may have to be cut, not the name of the value. */
@Composable
internal fun ActionRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    longLabel: Boolean = false,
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
            .padding(horizontal = 22.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, if (longLabel) Modifier.weight(1f).padding(end = 24.dp) else Modifier, color = Soft, fontSize = 22.sp,
            maxLines = if (longLabel) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
        Text(value, if (longLabel) Modifier else Modifier.weight(1f, fill = false), color = if (focused) Gold else Soft,
            fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
        // Above the fields: below them it would be out of sight.
        if (error != null) Text(error, color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        else Hint("من خرائط جوجل في الجوال: اضغط مطوّلاً على موقع المسجد فيظهر رقمان، الأول خط العرض والثاني خط الطول")
        TextRow("خط العرض", latText, onLat,
            modifier = Modifier.focusRequester(firstField), numeric = true,
            imeAction = ImeAction.Next, placeholder = latPlaceholder)
        TextRow("خط الطول", lngText, onLng, numeric = true,
            imeAction = ImeAction.Done, placeholder = lngPlaceholder)
        ActionButton("تم", primary = true, onClick = onDone)
    }
}

@Composable
internal fun ActionButton(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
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
            .padding(horizontal = if (compact) 36.dp else 48.dp, vertical = if (compact) 6.dp else 14.dp),
    ) {
        Text(text, color = if (focused) Bg else Soft, fontSize = if (compact) 22.sp else 26.sp, fontWeight = FontWeight.Bold)
    }
}
