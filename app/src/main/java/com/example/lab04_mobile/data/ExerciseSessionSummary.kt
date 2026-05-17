package com.example.lab04_mobile.data

data class ExerciseSessionSummary(
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val activeDurationMs: Long,
    val averageHeartRateBpm: Double,
    val totalCalories: Double,
    val totalDistanceMeters: Double,
)
