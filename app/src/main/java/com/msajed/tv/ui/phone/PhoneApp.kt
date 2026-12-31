package com.msajed.tv.ui.phone

import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Text
import com.msajed.tv.data.SettingsRepository
import com.msajed.tv.data.SettingsSnapshot
import com.msajed.tv.domain.DisplayStyle
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.rememberNow
import com.msajed.tv.ui.Bg
import com.msajed.tv.ui.CardBg
import com.msajed.tv.ui.DisplayTheme
import com.msajed.tv.ui.Formatters
import com.msajed.tv.ui.Gold
import com.msajed.tv.ui.Soft
import kotlinx.coroutines.delay
import java.time.Duration

private enum class PhoneTab(val arabic: String, val icon: Icon) {
    TIMES("المواقيت", Icon.CLOCK),
    ADHKAR("الأذكار", Icon.BOOK),
    SETTINGS("الإعدادات", Icon.SETTINGS),
}

/**
 * The app on a phone or tablet: the same times, texts and settings as the display of the mosque, for a hand instead
 * of a remote. [display] is that display itself; it can be opened from here.
 */
@Composable
internal fun PhoneApp(
    snapshot: SettingsSnapshot, repo: SettingsRepository, demoOffset: Duration, onBecomeDisplay: () -> Unit,
    display: @Composable (MosqueConfig, onLeave: () -> Unit) -> Unit,
) {
    val model = viewModel { PhoneModel(repo, snapshot.config) }
    val cfg = model.config
    var showDisplay by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(PhoneTab.TIMES) }

    DisplayTheme(cfg?.displayStyle ?: DisplayStyle.CLASSIC) {
        PhoneWindow(full = showDisplay, ground = Bg)
        if (cfg != null && showDisplay) {
            FullDisplay(onLeave = { showDisplay = false }) { display(cfg) { showDisplay = false } }
            return@DisplayTheme
        }
        BackHandler(enabled = cfg != null && tab != PhoneTab.TIMES) { tab = PhoneTab.TIMES }
        BackHandler(enabled = cfg != null && picking) { picking = false }
        Column(Modifier.fillMaxSize().background(Bg)) {
            Box(Modifier.weight(1f).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)),
                contentAlignment = Alignment.TopCenter) {
                when {
                    cfg == null || picking -> PhonePlacePicker(cfg, onBack = if (cfg == null) null else ({ picking = false }), onBecomeDisplay) { name, lat, lng ->
                        model.update((cfg ?: MosqueConfig()).copy(cityName = name, latitude = lat, longitude = lng))
                        picking = false
                    }
                    else -> {
                        val f = remember(cfg) { Formatters(cfg.useArabicDigits, cfg.hijri) }
                        val now by rememberNow(cfg.zoneId, demoOffset)
                        when (tab) {
                            PhoneTab.TIMES -> PhoneTimes(now, cfg, f, checkClock = demoOffset.isZero, onPlace = { picking = true },
                                onDisplay = { showDisplay = true })
                            PhoneTab.ADHKAR -> PhoneAdhkar(now, cfg)
                            PhoneTab.SETTINGS -> PhoneSettings(cfg, now.toLocalDate(), f, model.saveFailed, onPlace = { picking = true },
                                onDisplay = { showDisplay = true }, onChange = model::update)
                        }
                    }
                }
            }
            // The keyboard takes the place of the tabs.
            val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            if (cfg == null || picking || typing) Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)))
            else TabBar(tab) { tab = it }
        }
    }
}

@Composable
private fun TabBar(selected: PhoneTab, onSelect: (PhoneTab) -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(CardBg)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        horizontalArrangement = Arrangement.Center,
    ) {
        PhoneTab.entries.forEach { t ->
            val ink = if (t == selected) Gold else Soft.copy(alpha = .75f)
            Column(
                Modifier.weight(1f).heightIn(min = 60.dp).selectable(t == selected, role = Role.Tab) { onSelect(t) }.padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                PhoneIcon(t.icon, ink, 23.dp)
                Text(t.arabic, color = ink, fontSize = 13.sp, fontWeight = if (t == selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

/** The window belongs to the display when it is [full]: landscape, without the bars of the system, never sleeping. */
@Composable
private fun PhoneWindow(full: Boolean, ground: Color) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val view = LocalView.current
    SideEffect { view.keepScreenOn = full }
    LaunchedEffect(full, ground) {
        val window = activity.window
        val style = if (ground.luminance() > .5f && !full) SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        else SystemBarStyle.dark(Color.Transparent.toArgb())
        activity.enableEdgeToEdge(style, style)
        // The theme sets this flag, being made for a TV. Cleared, it brings the status bar back after any hide() below.
        if (full) window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN) else window.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        with(WindowCompat.getInsetsController(window, view)) {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (full) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.systemBars())
        }
        activity.requestedOrientation = if (full) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}

/** The display in the size it is laid out for, 960 x 540, scaled to this screen. A touch shows the way out for a moment. */
@Composable
private fun FullDisplay(onLeave: () -> Unit, content: @Composable () -> Unit) {
    var touched by remember { mutableIntStateOf(0) }
    var leaving by remember { mutableStateOf(true) }
    LaunchedEffect(touched) {
        leaving = true
        delay(4_000)
        leaving = false
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { touched++ } },
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val scale = min(maxWidth / 960, maxHeight / 540)
        CompositionLocalProvider(LocalDensity provides Density(density.density * scale.value, 1f)) {
            Box(Modifier.size(960.dp, 540.dp).clipToBounds()) { content() } // ornaments reach over the edge
        }
        if (leaving) PhoneButton("إغلاق شاشة المسجد", Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp), onClick = onLeave)
    }
}
