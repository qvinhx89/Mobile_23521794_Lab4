package com.example.lab04_mobile.presentation

data class ExerciseUiState(
    val screen: Screen = Screen.READY,
    val isTracking: Boolean = false,
    val isPaused: Boolean = false,
    val isSupported: Boolean = true,
    val durationMs: Long = 0L,
    val heartRate: Int? = null,
    val calories: Int = 0,
    val distanceKm: Double = 0.0,
    val laps: Int = 0,
    val statusMessage: String? = null,
    val exerciseTypeName: String = "Running",
    val heartRateZone: HeartRateZone = HeartRateZone.REST,
    val averagePaceSecPerKm: Int? = null,
    val bestDistanceKm: Float = 0f,
    val bestCalories: Int = 0,
    val bestDurationMs: Long = 0L,
) {
    enum class Screen { READY, TRACKING, ERROR }

    enum class HeartRateZone { REST, FAT_BURN, CARDIO, PEAK }
}
