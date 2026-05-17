package com.example.lab04_mobile.data

import android.content.Context

class SessionPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getBestDistanceKm(): Float = prefs.getFloat(KEY_BEST_DISTANCE_KM, 0f)

    fun getBestCalories(): Int = prefs.getInt(KEY_BEST_CALORIES, 0)

    fun getBestDurationMs(): Long = prefs.getLong(KEY_BEST_DURATION_MS, 0L)

    fun updateIfBetter(distanceKm: Float, calories: Int, durationMs: Long) {
        prefs.edit().apply {
            if (distanceKm > getBestDistanceKm()) putFloat(KEY_BEST_DISTANCE_KM, distanceKm)
            if (calories > getBestCalories()) putInt(KEY_BEST_CALORIES, calories)
            if (durationMs > getBestDurationMs()) putLong(KEY_BEST_DURATION_MS, durationMs)
            apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "fit_track_prefs"
        private const val KEY_BEST_DISTANCE_KM = "best_distance_km"
        private const val KEY_BEST_CALORIES = "best_calories"
        private const val KEY_BEST_DURATION_MS = "best_duration_ms"
    }
}
