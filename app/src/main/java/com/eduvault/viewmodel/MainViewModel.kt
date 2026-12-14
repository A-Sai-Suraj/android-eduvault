package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.local.UserPreferencesDataStore
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val academicRepository: AcademicRepository,
    preferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = preferencesDataStore.preferencesFlow
        .map { it.themeMode }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    init {
        viewModelScope.launch {
            runCatching { academicRepository.ensureSeeded() }
            _isReady.value = true
        }
    }
}
