package com.moanes.drivingtheory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.drivingtheory.usecase.ProgressSummaryUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val summaryUseCase: ProgressSummaryUseCase,
    private val licenseClass: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadSummary()
    }

    fun loadSummary() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val summary = summaryUseCase(licenseClass)
            _uiState.update { it.copy(summary = summary, isLoading = false) }
        }
    }

    fun selectDestination(key: String) {
        _uiState.update { it.copy(selectedDestination = key) }
    }
}
