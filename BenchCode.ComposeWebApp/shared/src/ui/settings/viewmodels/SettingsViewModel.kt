package org.codebench.composewebapp.ui.settings.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.codebench.composewebapp.data.settings.UserPreferencesRepository

class SettingsViewModel(
    private val repository: UserPreferencesRepository
) : ViewModel() {

    val counter: StateFlow<Int> = repository.counterFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    fun incrementCounter() {
        viewModelScope.launch {
            repository.incrementCounter()
        }
    }
}
