package com.example.lab04_mobile.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class HealthMeasureDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_SESSIONS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_START_TIME_MS INTEGER NOT NULL,
                $COLUMN_END_TIME_MS INTEGER NOT NULL,
                $COLUMN_ACTIVE_DURATION_MS INTEGER NOT NULL,
                $COLUMN_AVG_HEART_RATE_BPM REAL NOT NULL,
                $COLUMN_TOTAL_CALORIES REAL NOT NULL,
                $COLUMN_TOTAL_DISTANCE_METERS REAL NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SESSIONS")
        onCreate(db)
    }

    fun insertSession(summary: ExerciseSessionSummary) {
        val values = ContentValues().apply {
            put(COLUMN_START_TIME_MS, summary.startTimeEpochMs)
            put(COLUMN_END_TIME_MS, summary.endTimeEpochMs)
            put(COLUMN_ACTIVE_DURATION_MS, summary.activeDurationMs)
            put(COLUMN_AVG_HEART_RATE_BPM, summary.averageHeartRateBpm)
            put(COLUMN_TOTAL_CALORIES, summary.totalCalories)
            put(COLUMN_TOTAL_DISTANCE_METERS, summary.totalDistanceMeters)
        }
        writableDatabase.insert(TABLE_SESSIONS, null, values)
    }

    companion object {
        private const val DATABASE_NAME = "health_measure.db"
        private const val DATABASE_VERSION = 2

        private const val TABLE_SESSIONS = "session_summary"
        private const val COLUMN_ID = "id"
        private const val COLUMN_START_TIME_MS = "start_time_ms"
        private const val COLUMN_END_TIME_MS = "end_time_ms"
        private const val COLUMN_ACTIVE_DURATION_MS = "active_duration_ms"
        private const val COLUMN_AVG_HEART_RATE_BPM = "avg_heart_rate_bpm"
        private const val COLUMN_TOTAL_CALORIES = "total_calories"
        private const val COLUMN_TOTAL_DISTANCE_METERS = "total_distance_meters"
    }
}
