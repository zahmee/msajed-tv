package com.msajed.tv.ui.phone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.msajed.tv.data.SettingsRepository
import com.msajed.tv.domain.MosqueConfig
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

/** The settings on the phone screens: every change is used and saved at once, as people expect of a phone. */
internal class PhoneModel(private val repo: SettingsRepository, saved: MosqueConfig?) : ViewModel() {
    /** Null until a place has been chosen. */
    var config by mutableStateOf(saved)
        private set
    var saveFailed by mutableStateOf(false)
        private set
    private val writing = Mutex()

    fun update(c: MosqueConfig) {
        config = c
        // Turning the phone or leaving the app must not lose the last change.
        viewModelScope.launch(NonCancellable) {
            writing.withLock {
                if (config !== c) return@withLock // a newer one is waiting, with this change in it
                saveFailed = try {
                    repo.save(c, fromPhone = true)
                    false
                } catch (_: IOException) {
                    true
                }
            }
        }
    }
}
