package com.msajed.tv

import android.content.Intent
import android.content.ActivityNotFoundException
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.data.SettingsRepository
import com.msajed.tv.data.SettingsSnapshot
import com.msajed.tv.data.DeviceClock
import com.msajed.tv.data.DeviceKind
import com.msajed.tv.data.HomeScreen
import com.msajed.tv.data.SlidePictures
import com.msajed.tv.domain.ClockAnchor
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.PhaseEngine
import com.msajed.tv.domain.PrayerCalculator
import com.msajed.tv.ui.AppTheme
import com.msajed.tv.ui.CardBg
import com.msajed.tv.ui.ClockInvalidScreen
import com.msajed.tv.ui.Formatters
import com.msajed.tv.ui.MosqueScreen
import com.msajed.tv.ui.SettingsScreen
import com.msajed.tv.ui.Soft
import com.msajed.tv.ui.StatusScreen
import com.msajed.tv.ui.ClockVerificationScreen
import com.msajed.tv.ui.phone.PhoneApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.catch
import java.io.IOException
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A display is always landscape. A phone turns as its owner likes, except while it shows the display.
        if (!DeviceKind.isHandheld(this)) requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        val repo = SettingsRepository(applicationContext)
        val demoOffset = demoOffsetFrom(intent)

        setContent {
            AppTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    App(repo, demoOffset)
                }
            }
        }
    }

    /**
     * Debug builds only: `adb shell am start -n com.msajed.tv/.MainActivity --es demo_at 2026-11-06T11:58`
     * shifts the app's clock so every screen can be previewed without changing the device time.
     */
    private fun demoOffsetFrom(intent: Intent?): Duration {
        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val at = intent?.getStringExtra("demo_at") ?: return Duration.ZERO
        if (!debuggable) return Duration.ZERO
        return runCatching {
            val zone = ZoneId.of("Asia/Riyadh")
            Duration.between(ZonedDateTime.now(zone), LocalDateTime.parse(at).atZone(zone))
        }.getOrDefault(Duration.ZERO)
    }
}

private data class Loaded(val snapshot: SettingsSnapshot? = null, val error: String? = null)

@Composable
private fun App(repo: SettingsRepository, demoOffset: Duration) {
    var retry by remember { mutableIntStateOf(0) }
    val loaded by remember(retry) {
        repo.snapshot.map { Loaded(snapshot = it) }.catch { e ->
            if (e is IOException) emit(Loaded(error = "تعذّرت قراءة إعدادات المسجد. لم تُستبدل بياناتك. تحقق من مساحة التخزين وأعد المحاولة."))
            else throw e
        }
    }.collectAsState(initial = null)
    var editing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }
    /** Chosen on the first page of a touch device that hangs in a mosque. Saving from the setup then keeps it a display. */
    var asDisplay by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val state = loaded ?: return // still reading settings (a few ms)
    val context = LocalContext.current
    val handheld = remember { DeviceKind.isHandheld(context) }
    val onPhone = state.snapshot
    if (handheld && onPhone != null && (onPhone.config == null && !asDisplay || onPhone.phone)) {
        PhoneApp(onPhone, repo, demoOffset, onBecomeDisplay = { asDisplay = true }) { cfg, onLeave ->
            Display(cfg, demoOffset, onPhone.clockAnchor, onPhone.lastGoodClock, repo, onOpenSettings = onLeave, onLeave = onLeave)
        }
        return
    }
    // A touch panel that is a display, by that choice or because it was set up before there were phone screens.
    if (handheld) LocalActivity.current?.let {
        SideEffect {
            it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            it.window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN) // the phone screens clear it
        }
    }
    // The display of a mosque must never sleep. Before the first setup there is no display yet, and the device may.
    val view = LocalView.current
    val awake = state.snapshot == null || state.snapshot.config != null
    SideEffect { view.keepScreenOn = awake }
    if (state.error != null) {
        StatusScreen("تعذّرت قراءة الإعدادات", state.error, "إعادة المحاولة") { retry++ }
        return
    }
    val snapshot = state.snapshot ?: return
    val cfg = snapshot.config

    if (cfg == null || editing) {
        SettingsScreen(
            initial = cfg ?: MosqueConfig(),
            onSave = {
                if (!saving) scope.launch {
                    saving = true
                    saveError = null
                    try {
                        repo.save(it)
                        editing = false
                    } catch (_: IOException) {
                        saveError = "تعذّر الحفظ. بقيت تعديلاتك هنا؛ تحقق من مساحة التخزين ثم أعد المحاولة."
                    } finally { saving = false }
                }
            },
            onCancel = when {
                cfg != null -> ({ editing = false; saveError = null })
                asDisplay -> ({ asDisplay = false; saveError = null })
                else -> null
            },
            saving = saving,
            storageError = saveError,
            today = remember { ZonedDateTime.now((cfg ?: MosqueConfig()).zoneId).plus(demoOffset).toLocalDate() },
        )
    } else {
        Display(cfg, demoOffset, snapshot.clockAnchor, snapshot.lastGoodClock, repo,
            onOpenSettings = { editing = true; saveError = null })
    }
}

@Composable
private fun Display(
    cfg: MosqueConfig,
    demoOffset: Duration,
    clockAnchor: ClockAnchor?,
    lastGoodClock: ClockAnchor?,
    repo: SettingsRepository,
    onOpenSettings: () -> Unit,
    /** On a phone the display is one of the app's screens, and BACK returns from it at once. */
    onLeave: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val now by rememberNow(cfg.zoneId, demoOffset)
    val clockOk = PhaseEngine.isClockPlausible(now)
    val zoneOk = PhaseEngine.isDeviceZoneCorrect(now, ZoneId.systemDefault())
    val deviceClock = remember { DeviceClock(context) }
    val scope = rememberCoroutineScope()
    var clockSaving by remember { mutableStateOf(false) }
    var clockError by remember { mutableStateOf<String?>(null) }
    var confirmed by remember { mutableStateOf<ClockAnchor?>(null) }
    val trusted = if (!demoOffset.isZero) true else deviceClock.trusted(confirmed ?: clockAnchor, lastGoodClock)

    // Record the last trusted moment every few minutes: after a power cut, an offline box whose RTC
    // kept time resumes from it without manual confirmation (ClockTrust.continuesFrom).
    val currentAnchor by rememberUpdatedState(confirmed ?: clockAnchor)
    val currentLastGood by rememberUpdatedState(lastGoodClock)
    val recordClock = trusted && clockOk && demoOffset.isZero
    LaunchedEffect(recordClock) {
        if (!recordClock) return@LaunchedEffect
        while (true) {
            val sample = deviceClock.anchor()
            if (deviceClock.trusted(currentAnchor, currentLastGood)) {
                try { repo.saveLastGoodClock(sample) } catch (_: IOException) { }
            }
            delay(5 * 60_000L)
        }
    }

    fun openDateSettings() {
        try { context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) }
        catch (_: ActivityNotFoundException) { clockError = "افتح إعدادات التاريخ والوقت من قائمة الجهاز." }
        catch (_: SecurityException) { clockError = "لا يسمح الجهاز بفتح ضبط الوقت من التطبيق. افتحه من قائمة الجهاز." }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(clockOk, zoneOk, trusted) { if (clockOk && zoneOk && trusted) focus.requestFocus() }

    // One stray press of BACK must not close the display; a second one leaves it, as Google Play asks of TV apps.
    // As the home screen of the device there is nowhere to go back to.
    val activity = LocalActivity.current
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(leaving) {
        if (leaving) {
            delay(4_000)
            leaving = false
        }
    }
    BackHandler {
        when {
            onLeave != null -> onLeave()
            HomeScreen.isOurs(context) -> Unit
            leaving -> activity?.finish()
            else -> leaving = true
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onKeyEvent { e ->
                val native = e.nativeKeyEvent
                val down = e.type == KeyEventType.KeyDown
                val ok = e.key == Key.DirectionCenter || e.key == Key.Enter
                when {
                    down && (e.key == Key.Menu || native.keyCode == AndroidKeyEvent.KEYCODE_SETTINGS) -> {
                        onOpenSettings(); true
                    }
                    down && ok && (native.isLongPress || native.repeatCount >= 10) -> {
                        onOpenSettings(); true
                    }
                    // Short press acts on release, so a long press still reaches the mosque settings.
                    e.type == KeyEventType.KeyUp && ok && !native.isCanceled && !(clockOk && zoneOk) -> {
                        openDateSettings()
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
    ) {
        if (!clockOk || !zoneOk || !trusted) {
            ClockVerificationScreen(now, canConfirm = clockOk && zoneOk, saving = clockSaving, error = clockError,
                message = when {
                    !clockOk -> "تاريخ الجهاز خارج النطاق المدعوم. اضبط التاريخ والوقت أولاً."
                    !zoneOk -> "اضبط المنطقة الزمنية على توقيت السعودية أولاً."
                    else -> "تعذّر التأكد من الساعة: رجعت إلى الوراء، أو تغيّرت يدوياً، أو طال انقطاع الجهاز أكثر من أسبوع، أو هذا أول تشغيل. قارن التاريخ والوقت بهاتفك قبل اعتماد المواقيت."
                },
                onDateSettings = ::openDateSettings,
                onConfirm = {
                    if (!clockSaving) scope.launch {
                        clockSaving = true
                        clockError = null
                        try {
                            val anchor = deviceClock.anchor()
                            repo.confirmClock(anchor)
                            deviceClock.confirmForSession(anchor)
                            confirmed = anchor
                            if (!deviceClock.trusted(anchor)) clockError = "وقت الجهاز يخالف الوقت الشبكي المتاح. اضبط الساعة ثم أعد المحاولة."
                        } catch (_: IOException) { clockError = "تعذّر حفظ تأكيد الوقت. أعد المحاولة." }
                        finally { clockSaving = false }
                    }
                })
        } else {
            val date = now.toLocalDate()
            val f = remember(cfg) { Formatters(cfg.useArabicDigits, cfg.hijri) }
            // Recomputed only when the date or settings change.
            val today = remember(date, cfg) { PrayerCalculator.compute(date, cfg) }
            val tomorrowFajr = remember(date, cfg) { PrayerCalculator.compute(date.plusDays(1), cfg).fajr }
            val phase = PhaseEngine.phaseAt(now, today, tomorrowFajr, cfg)
            val pictures = remember { SlidePictures.list(context) } // read again after every visit to the settings
            MosqueScreen(now, today, phase, cfg, f, zoneWarning = !zoneOk, pictures = pictures)
        }
        if (leaving) Text("اضغط رجوع مرة أخرى للخروج", color = Soft, fontSize = 22.sp,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 28.dp)
                .background(CardBg, RoundedCornerShape(50)).padding(horizontal = 28.dp, vertical = 10.dp))
    }
}

/** Ticks on every wall-clock second boundary. */
@Composable
internal fun rememberNow(zone: ZoneId, offset: Duration): State<ZonedDateTime> =
    produceState(initialValue = ZonedDateTime.now(zone).plus(offset), zone, offset) {
        while (true) {
            value = ZonedDateTime.now(zone).plus(offset)
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
