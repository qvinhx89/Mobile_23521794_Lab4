package com.example.lab04_mobile.presentation

data class ExerciseUiState(
    val screen: Screen = Screen.TRACKING,
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val isSupported: Boolean = true,
    val durationMs: Long = 0L,
    val heartRate: Int? = null,
    val calories: Int = 0,
    val distanceKm: Double = 0.0,
    val laps: Int = 1,
    val statusMessage: String? = null,
) {
    enum class Screen {
        TRACKING,
        ERROR
    }
}
