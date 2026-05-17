package com.example.lab04_mobile.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.health.services.client.ExerciseUpdateListener
import androidx.health.services.client.HealthServices
import androidx.health.services.client.data.DataPoint
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.ExerciseConfig
import androidx.health.services.client.data.ExerciseType
import com.example.lab04_mobile.R
import com.example.lab04_mobile.data.ExerciseSessionSummary
import com.example.lab04_mobile.data.HealthMeasureDatabaseHelper
import com.example.lab04_mobile.data.HealthMeasureRepository
import com.example.lab04_mobile.data.SessionPreferences
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val healthServicesClient by lazy { HealthServices.getClient(this) }
    private val exerciseClient by lazy { healthServicesClient.exerciseClient }

    private val repository by lazy {
        HealthMeasureRepository(HealthMeasureDatabaseHelper(this))
    }
    private val sessionPrefs by lazy { SessionPreferences(this) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var uiState by mutableStateOf(ExerciseUiState())

    private var isExerciseActive = false
    private var isPaused = false
    private var isSupported = false
    private var sessionStartEpochMs = 0L

    private var selectedExerciseType = ExerciseType.RUNNING

    private var currentHeartRate: Int? = null
    private var heartRateSum = 0.0
    private var heartRateCount = 0
    private var totalCalories = 0.0
    private var totalDistanceMeters = 0.0
    private var lastActiveDurationMs = 0L
    private var lapCount = 0

    private var exerciseDataTypes: Set<DataType> = setOf(
        DataType.HEART_RATE_BPM,
        DataType.TOTAL_CALORIES,
        DataType.DISTANCE,
        DataType.ACTIVE_EXERCISE_DURATION,
    )

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = requiredPermissions().all { result[it] == true }
        uiState = uiState.copy(
            statusMessage = if (allGranted) null
            else getString(R.string.status_permission_denied)
        )
    }

    private val exerciseUpdateListener = object : ExerciseUpdateListener {
        override fun onExerciseUpdate(update: androidx.health.services.client.data.ExerciseUpdate) {
            if (update.state.isEnded) return

            isPaused = update.state.isPaused
            updateHeartRate(update.latestMetrics)
            updateCalories(update.latestMetrics)
            updateDistance(update.latestMetrics)
            updateDuration(update.activeDuration.toMillis())
            updateUiState()

            OngoingExerciseService.update(this@MainActivity, lastActiveDurationMs, isPaused)
        }

        override fun onLapSummary(lapSummary: androidx.health.services.client.data.ExerciseLapSummary) {
            lapCount += 1
            updateUiState()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            HealthMeasureScreen(
                uiState = uiState,
                onStart = { handleStart() },
                onEnd = { endExercise() },
                onPauseResume = { togglePauseResume() },
            )
        }

        loadBestRecords()
        checkExerciseSupport()
    }

    // --- Permission handling --------------------------------------------------

    private fun requestRequiredPermissions() {
        val missing = requiredPermissions().filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) requestPermissionsLauncher.launch(missing.toTypedArray())
    }

    private fun requiredPermissions(): List<String> {
        val list = mutableListOf(Manifest.permission.ACTIVITY_RECOGNITION)
        if (exerciseDataTypes.contains(DataType.HEART_RATE_BPM)) {
            list.add(Manifest.permission.BODY_SENSORS)
        }
        if (exerciseDataTypes.contains(DataType.DISTANCE)) {
            list.add(Manifest.permission.ACCESS_FINE_LOCATION)
            list.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return list
    }

    private fun hasAllPermissions(): Boolean =
        requiredPermissions().all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

    // --- Exercise support check -----------------------------------------------

    private fun checkExerciseSupport() {
        Futures.addCallback(
            exerciseClient.capabilities,
            object : FutureCallback<androidx.health.services.client.data.ExerciseCapabilities> {
                override fun onSuccess(result: androidx.health.services.client.data.ExerciseCapabilities?) {
                    val caps = result ?: return
                    val supported = caps.supportedExerciseTypes
                    if (supported.isEmpty()) { setUnsupported(); return }

                    val preferred = listOf(ExerciseType.RUNNING, ExerciseType.WALKING)
                        .firstOrNull { supported.contains(it) }
                    selectedExerciseType = preferred ?: supported.first()

                    val typeCaps = caps.getExerciseTypeCapabilities(selectedExerciseType)
                    val desired = setOf(
                        DataType.HEART_RATE_BPM, DataType.TOTAL_CALORIES,
                        DataType.DISTANCE, DataType.ACTIVE_EXERCISE_DURATION,
                    )
                    val resolved = desired.intersect(typeCaps.supportedDataTypes)
                        .ifEmpty { typeCaps.supportedDataTypes }
                    if (resolved.isEmpty()) { setUnsupported(); return }

                    exerciseDataTypes = resolved
                    isSupported = true
                    uiState = uiState.copy(
                        isSupported = true,
                        statusMessage = null,
                        exerciseTypeName = exerciseTypeName(selectedExerciseType),
                    )
                    requestRequiredPermissions()
                }

                override fun onFailure(t: Throwable) {
                    uiState = uiState.copy(
                        isSupported = false,
                        statusMessage = getString(R.string.status_health_services_unavailable),
                    )
                }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

    private fun setUnsupported() {
        uiState = uiState.copy(
            isSupported = false,
            statusMessage = getString(R.string.status_not_supported),
        )
    }

    // --- User-initiated flow --------------------------------------------------

    private fun handleStart() {
        if (!hasAllPermissions()) {
            requestRequiredPermissions()
            return
        }
        startExercise()
    }

    private fun startExercise() {
        val config = ExerciseConfig.builder()
            .setExerciseType(selectedExerciseType)
            .setDataTypes(exerciseDataTypes)
            .setAutoPauseAndResume(false)
            .build()

        resetSessionStats()
        isExerciseActive = true
        isPaused = false
        sessionStartEpochMs = System.currentTimeMillis()
        uiState = uiState.copy(screen = ExerciseUiState.Screen.TRACKING)
        updateUiState()

        Futures.addCallback(
            exerciseClient.setUpdateListener(exerciseUpdateListener),
            object : FutureCallback<Void> {
                override fun onSuccess(result: Void?) {
                    Futures.addCallback(
                        exerciseClient.startExercise(config),
                        object : FutureCallback<Void> {
                            override fun onSuccess(result: Void?) {
                                OngoingExerciseService.start(this@MainActivity, 0L, false)
                            }
                            override fun onFailure(t: Throwable) { handleExerciseError(t) }
                        },
                        ContextCompat.getMainExecutor(this@MainActivity),
                    )
                }
                override fun onFailure(t: Throwable) { handleExerciseError(t) }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

    private fun togglePauseResume() {
        if (!isExerciseActive) return

        val future = if (isPaused) exerciseClient.resumeExercise() else exerciseClient.pauseExercise()
        Futures.addCallback(
            future,
            object : FutureCallback<Void> {
                override fun onSuccess(result: Void?) {
                    isPaused = !isPaused
                    updateUiState()
                    OngoingExerciseService.update(this@MainActivity, lastActiveDurationMs, isPaused)
                }
                override fun onFailure(t: Throwable) { handleExerciseError(t) }
            },
            ContextCompat.getMainExecutor(this),
        )
    }

    private fun endExercise() {
        if (!isExerciseActive) return

        isExerciseActive = false
        isPaused = false

        val endTime = System.currentTimeMillis()
        val avgHeartRate = if (heartRateCount > 0) heartRateSum / heartRateCount else 0.0
        val summary = ExerciseSessionSummary(
            startTimeEpochMs = sessionStartEpochMs,
            endTimeEpochMs = endTime,
            activeDurationMs = lastActiveDurationMs,
            averageHeartRateBpm = avgHeartRate,
            totalCalories = totalCalories,
            totalDistanceMeters = totalDistanceMeters,
        )

        scope.launch {
            repository.saveSession(summary)
            val distKm = (totalDistanceMeters / 1000.0).toFloat()
            sessionPrefs.updateIfBetter(distKm, totalCalories.roundToInt(), lastActiveDurationMs)
            loadBestRecords()
        }

        exerciseClient.endExercise()
        exerciseClient.clearUpdateListener(exerciseUpdateListener)
        OngoingExerciseService.stop(this)

        uiState = uiState.copy(
            screen = ExerciseUiState.Screen.READY,
            isTracking = false,
            isPaused = false,
        )
    }

    // --- Metric updates -------------------------------------------------------

    private fun updateHeartRate(metrics: Map<DataType, List<DataPoint>>) {
        val bpm = metrics[DataType.HEART_RATE_BPM]
            ?.lastOrNull()?.value?.asDouble()?.roundToInt() ?: return
        currentHeartRate = bpm
        heartRateSum += bpm
        heartRateCount += 1
    }

    private fun updateCalories(metrics: Map<DataType, List<DataPoint>>) {
        val pts = metrics[DataType.TOTAL_CALORIES] ?: return
        totalCalories += pts.sumOf { it.value.asDouble() }
    }

    private fun updateDistance(metrics: Map<DataType, List<DataPoint>>) {
        val pts = metrics[DataType.DISTANCE] ?: return
        totalDistanceMeters += pts.sumOf { it.value.asDouble() }
    }

    private fun updateDuration(activeDurationMs: Long) {
        lastActiveDurationMs = activeDurationMs
    }

    private fun updateUiState() {
        uiState = uiState.copy(
            isTracking = isExerciseActive,
            isPaused = isPaused,
            isSupported = isSupported,
            durationMs = lastActiveDurationMs,
            heartRate = currentHeartRate,
            calories = totalCalories.roundToInt(),
            distanceKm = totalDistanceMeters / 1000.0,
            laps = lapCount,
            heartRateZone = classifyHeartRateZone(currentHeartRate),
        )
    }

    private fun resetSessionStats() {
        currentHeartRate = null
        heartRateSum = 0.0
        heartRateCount = 0
        totalCalories = 0.0
        totalDistanceMeters = 0.0
        lastActiveDurationMs = 0L
        lapCount = 0
    }

    private fun loadBestRecords() {
        uiState = uiState.copy(
            bestDistanceKm = sessionPrefs.getBestDistanceKm(),
            bestCalories = sessionPrefs.getBestCalories(),
            bestDurationMs = sessionPrefs.getBestDurationMs(),
        )
    }

    private fun handleExerciseError(t: Throwable) {
        val msg = if (t is java.util.concurrent.CancellationException) {
            getString(R.string.status_health_services_unavailable)
        } else {
            t.message
        }
        uiState = uiState.copy(statusMessage = msg)
    }

    // --- Helpers --------------------------------------------------------------

    private fun classifyHeartRateZone(bpm: Int?): ExerciseUiState.HeartRateZone = when {
        bpm == null -> ExerciseUiState.HeartRateZone.REST
        bpm < 100   -> ExerciseUiState.HeartRateZone.REST
        bpm < 130   -> ExerciseUiState.HeartRateZone.FAT_BURN
        bpm < 160   -> ExerciseUiState.HeartRateZone.CARDIO
        else        -> ExerciseUiState.HeartRateZone.PEAK
    }

    private fun exerciseTypeName(type: ExerciseType): String = when (type) {
        ExerciseType.RUNNING -> getString(R.string.exercise_type_running)
        ExerciseType.WALKING -> getString(R.string.exercise_type_walking)
        else                 -> getString(R.string.exercise_type_other)
    }

    override fun onDestroy() {
        super.onDestroy()
        exerciseClient.clearUpdateListener(exerciseUpdateListener)
        scope.cancel()
    }
}
