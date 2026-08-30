package com.hendri.callblocker.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hendri.callblocker.data.model.BlockedCallLog
import com.hendri.callblocker.data.repository.BlockerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(private val repository: BlockerRepository) : ViewModel() {

    val history: StateFlow<List<BlockedCallLog>> = repository.blockedCalls
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clear() {
        viewModelScope.launch { repository.clearHistory() }
    }
}
