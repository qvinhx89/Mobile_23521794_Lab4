package com.example.lab04_mobile.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HealthMeasureRepository(private val dbHelper: HealthMeasureDatabaseHelper) {

    suspend fun saveSession(summary: ExerciseSessionSummary) {
        withContext(Dispatchers.IO) {
            dbHelper.insertSession(summary)
        }
    }
}

