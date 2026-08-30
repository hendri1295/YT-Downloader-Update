package com.hendri.callblocker.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.hendri.callblocker.CallBlockerApp
import com.hendri.callblocker.ui.blocklist.BlockListViewModel
import com.hendri.callblocker.ui.history.HistoryViewModel
import com.hendri.callblocker.ui.settings.SettingsViewModel

/** Central place that wires ViewModels to their dependencies from [CallBlockerApp]. */
object AppViewModelProvider {

    val Factory: ViewModelProvider.Factory = viewModelFactory {
        initializer { BlockListViewModel(app().repository) }
        initializer { HistoryViewModel(app().repository) }
        initializer { SettingsViewModel(app().repository, app().settings) }
    }

    private fun CreationExtras.app(): CallBlockerApp =
        this[APPLICATION_KEY] as CallBlockerApp
}
