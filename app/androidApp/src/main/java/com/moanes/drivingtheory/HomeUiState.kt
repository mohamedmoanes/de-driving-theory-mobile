package com.moanes.drivingtheory

import com.drivingtheory.usecase.ProgressSummary

data class HomeUiState(
    val summary: ProgressSummary? = null,
    val isLoading: Boolean = true,
    val selectedDestination: String? = null,
)
