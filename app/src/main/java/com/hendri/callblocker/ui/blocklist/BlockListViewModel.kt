package com.hendri.callblocker.ui.blocklist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hendri.callblocker.data.model.BlockType
import com.hendri.callblocker.data.model.BlockedNumber
import com.hendri.callblocker.data.repository.BlockerRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BlockListViewModel(private val repository: BlockerRepository) : ViewModel() {

    val rules: StateFlow<List<BlockedNumber>> = repository.blockedNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addRule(number: String, type: BlockType, label: String) {
        viewModelScope.launch { repository.addRule(number, type, label) }
    }

    fun setEnabled(rule: BlockedNumber, enabled: Boolean) {
        viewModelScope.launch { repository.toggle(rule, enabled) }
    }

    fun delete(rule: BlockedNumber) {
        viewModelScope.launch { repository.delete(rule) }
    }
}
