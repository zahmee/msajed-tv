package com.msajed.tv

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.MaterialTheme
import com.msajed.tv.data.SettingsRepository
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.PhaseEngine
import com.msajed.tv.domain.PrayerCalculator
import com.msajed.tv.ui.ClockInvalidScreen
import com.msajed.tv.ui.Formatters
import com.msajed.tv.ui.MosqueScreen
import com.msajed.tv.ui.SettingsScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mosque display must never sleep.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val repo = SettingsRepository(applicationContext)
        val demoOffset = demoOffsetFrom(intent)

        setContent {
            MaterialTheme {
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

private data class Loaded(val cfg: MosqueConfig?)

@Composable
private fun App(repo: SettingsRepository, demoOffset: Duration) {
    val loaded by remember { repo.config.map { Loaded(it) } }.collectAsState(initial = null)
    var editing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val state = loaded ?: return // still reading settings (a few ms)
    val cfg = state.cfg

    if (cfg == null || editing) {
        SettingsScreen(
            initial = cfg ?: MosqueConfig(),
            onSave = {
                scope.launch { repo.save(it) }
                editing = false
            },
            onCancel = if (cfg != null) ({ editing = false }) else null,
        )
    } else {
        Display(cfg, demoOffset, onOpenSettings = { editing = true })
    }
}

@Composable
private fun Display(cfg: MosqueConfig, demoOffset: Duration, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val now by rememberNow(cfg.zoneId, demoOffset)
    val clockOk = PhaseEngine.isClockPlausible(now)
    val zoneOk = PhaseEngine.isDeviceZoneCorrect(now, ZoneId.systemDefault())
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    // Kiosk behaviour: BACK never leaves the display.
    BackHandler { }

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
                        context.startActivity(
                            Intent(Settings.ACTION_DATE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        true
                    }
                    else -> false
                }
            }
            .focusable(),
    ) {
        if (!clockOk) {
            ClockInvalidScreen()
        } else {
            val date = now.toLocalDate()
            val f = remember(cfg) { Formatters(cfg.useArabicDigits, cfg.hijriOffsetDays) }
            // Recomputed only when the date or settings change.
            val today = remember(date, cfg) { PrayerCalculator.compute(date, cfg) }
            val tomorrowFajr = remember(date, cfg) { PrayerCalculator.compute(date.plusDays(1), cfg).fajr }
            val phase = PhaseEngine.phaseAt(now, today, tomorrowFajr, cfg)
            MosqueScreen(now, today, phase, cfg, f, zoneWarning = !zoneOk)
        }
    }
}

/** Ticks on every wall-clock second boundary. */
@Composable
private fun rememberNow(zone: ZoneId, offset: Duration): State<ZonedDateTime> =
    produceState(initialValue = ZonedDateTime.now(zone).plus(offset), zone, offset) {
        while (true) {
            value = ZonedDateTime.now(zone).plus(offset)
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
