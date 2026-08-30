package com.hendri.callblocker.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hendri.callblocker.data.model.BlockType
import com.hendri.callblocker.data.prefs.AppSettings
import com.hendri.callblocker.data.prefs.SettingsDataStore
import com.hendri.callblocker.data.repository.BlockerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: BlockerRepository,
    private val settingsStore: SettingsDataStore,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsStore.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setBlockingEnabled(value: Boolean) =
        viewModelScope.launch { settingsStore.setBlockingEnabled(value) }

    fun setBlockUnknown(value: Boolean) =
        viewModelScope.launch { settingsStore.setBlockUnknown(value) }

    fun setShowNotifications(value: Boolean) =
        viewModelScope.launch { settingsStore.setShowNotifications(value) }

    /** Produce the export JSON off the main thread, then hand it back to the UI. */
    fun exportJson(onReady: (String) -> Unit) {
        viewModelScope.launch { onReady(repository.exportToJson()) }
    }

    fun importJson(json: String, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { repository.importFromJson(json) }
            onResult(result)
        }
    }

    /** Shortcut: turn the most recently blocked number into a permanent EXACT rule. */
    fun blockLastNumber(onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val last = repository.latestBlocked()
            if (last == null || last.number.isBlank()) {
                onResult(null)
            } else {
                repository.addRule(last.number, BlockType.EXACT, label = "Quick blocked")
                onResult(last.number)
            }
        }
    }
}
