package com.msajed.tv

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.MaterialTheme
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.PhaseEngine
import com.msajed.tv.domain.PrayerCalculator
import com.msajed.tv.ui.Formatters
import com.msajed.tv.ui.MosqueScreen
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mosque display must never sleep.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // TODO: load from DataStore (set up once at install time).
        val cfg = MosqueConfig()

        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    App(cfg)
                }
            }
        }
    }
}

@Composable
private fun App(cfg: MosqueConfig) {
    val now by rememberNow(cfg.zoneId)
    val date = now.toLocalDate()
    val formatters = remember(cfg.useArabicDigits) { Formatters(cfg.useArabicDigits) }
    // Recomputed only when the date changes.
    val today = remember(date, cfg) { PrayerCalculator.compute(date, cfg) }
    val tomorrowFajr = remember(date, cfg) { PrayerCalculator.compute(date.plusDays(1), cfg).fajr }

    val phase = PhaseEngine.phaseAt(now, today, tomorrowFajr, cfg)
    MosqueScreen(now, today, phase, cfg, formatters)
}

/** Ticks on every wall-clock second boundary. */
@Composable
private fun rememberNow(zone: ZoneId): State<ZonedDateTime> =
    produceState(initialValue = ZonedDateTime.now(zone), zone) {
        while (true) {
            value = ZonedDateTime.now(zone)
            delay(1000 - System.currentTimeMillis() % 1000)
        }
    }
