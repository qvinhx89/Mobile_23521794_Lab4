package com.example.lab04_mobile.util

object DurationFormatter {
    fun formatMinutesSeconds(durationMs: Long): String {
        val totalSeconds = durationMs.coerceAtLeast(0L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format("%02dm %02ds", minutes, seconds)
    }
}
