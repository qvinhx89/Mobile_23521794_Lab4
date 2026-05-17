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
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * MainActivity - Health Measure Application
 *
 * Wear OS app that tracks heart rate, calories, distance, and active duration
 * using Health Services ExerciseClient.
 */
class MainActivity : ComponentActivity() {

    // Health Services
    private val healthServicesClient by lazy {
        HealthServices.getClient(this)
    }
    private val exerciseClient by lazy {
        healthServicesClient.exerciseClient
    }

    // Persistence
    private val repository by lazy {
        HealthMeasureRepository(HealthMeasureDatabaseHelper(this))
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var uiState by mutableStateOf(ExerciseUiState())

    private var isExerciseActive = false
    private var isPaused = false
    private var isSupported = false
    private var startRequested = false
    private var sessionStartEpochMs = 0L

    private var selectedExerciseType = ExerciseType.RUNNING

    private var currentHeartRate: Int? = null
    private var heartRateSum = 0.0
    private var heartRateCount = 0
    private var totalCalories = 0.0
    private var totalDistanceMeters = 0.0
    private var lastActiveDurationMs = 0L
    private var lapCount = 1

    private var exerciseDataTypes: Set<DataType> = setOf(
        DataType.HEART_RATE_BPM,
        DataType.TOTAL_CALORIES,
        DataType.DISTANCE,
        DataType.ACTIVE_EXERCISE_DURATION
    )

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = requiredPermissions().all { result[it] == true }
        if (!allGranted) {
            uiState = uiState.copy(statusMessage = getString(R.string.status_permission_denied))
        } else {
            uiState = uiState.copy(statusMessage = null)
            maybeStartExercise()
        }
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
                onEnd = { endExercise() },
                onPauseResume = { togglePauseResume() }
            )
        }

        checkExerciseSupport()
    }

    private fun requestRequiredPermissions() {
        val permissions = requiredPermissions()
        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missingPermissions.isNotEmpty()) {
            requestPermissionsLauncher.launch(missingPermissions.toTypedArray())
        }
    }

    private fun requiredPermissions(): List<String> {
        val permissions = mutableListOf<String>()
        permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
        if (exerciseDataTypes.contains(DataType.HEART_RATE_BPM)) {
            permissions.add(Manifest.permission.BODY_SENSORS)
        }
        if (exerciseDataTypes.contains(DataType.DISTANCE)) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return permissions
    }

    private fun checkExerciseSupport() {
        val capabilitiesFuture = exerciseClient.capabilities
        Futures.addCallback(
            capabilitiesFuture,
            object : FutureCallback<androidx.health.services.client.data.ExerciseCapabilities> {
                override fun onSuccess(result: androidx.health.services.client.data.ExerciseCapabilities?) {
                    val capabilities = result ?: return
                    val supportedTypes = capabilities.supportedExerciseTypes
                    if (supportedTypes.isEmpty()) {
                        uiState = uiState.copy(
                            screen = ExerciseUiState.Screen.TRACKING,
                            isSupported = false,
                            statusMessage = getString(R.string.status_not_supported)
                        )
                        return
                    }

                    val preferredType = listOf(ExerciseType.RUNNING, ExerciseType.WALKING)
                        .firstOrNull { supportedTypes.contains(it) }
                    selectedExerciseType = preferredType ?: supportedTypes.first()

                    val desiredDataTypes = setOf(
                        DataType.HEART_RATE_BPM,
                        DataType.TOTAL_CALORIES,
                        DataType.DISTANCE,
                        DataType.ACTIVE_EXERCISE_DURATION
                    )
                    val typeCaps = capabilities.getExerciseTypeCapabilities(selectedExerciseType)
                    val supportedDataTypes = typeCaps.supportedDataTypes
                    val requested = desiredDataTypes.intersect(supportedDataTypes)
                    val resolvedDataTypes = when {
                        requested.isNotEmpty() -> requested
                        supportedDataTypes.isNotEmpty() -> supportedDataTypes
                        else -> emptySet()
                    }
                    if (resolvedDataTypes.isEmpty()) {
                        uiState = uiState.copy(
                            screen = ExerciseUiState.Screen.TRACKING,
                            isSupported = false,
                            statusMessage = getString(R.string.status_not_supported)
                        )
                        return
                    }

                    exerciseDataTypes = resolvedDataTypes
                    isSupported = true
                    uiState = uiState.copy(isSupported = true, statusMessage = null)
                    requestRequiredPermissions()
                    maybeStartExercise()
                }

                override fun onFailure(t: Throwable) {
                    val message = if (t is java.util.concurrent.CancellationException) {
                        getString(R.string.status_health_services_unavailable)
                    } else {
                        getString(R.string.status_not_supported)
                    }
                    uiState = uiState.copy(
                        screen = ExerciseUiState.Screen.TRACKING,
                        isSupported = false,
                        statusMessage = message
                    )
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }


    private fun startExercise() {
        if (!hasAllPermissions()) {
            requestRequiredPermissions()
            return
        }

        val config = ExerciseConfig.builder()
            .setExerciseType(selectedExerciseType)
            .setDataTypes(exerciseDataTypes)
            .setAutoPauseAndResume(false)
            .build()

        resetSessionStats()
        isExerciseActive = true
        isPaused = false
        sessionStartEpochMs = System.currentTimeMillis()
        updateUiState()

        val setListenerFuture = exerciseClient.setUpdateListener(exerciseUpdateListener)
        Futures.addCallback(
            setListenerFuture,
            object : FutureCallback<Void> {
                override fun onSuccess(result: Void?) {
                    val startFuture = exerciseClient.startExercise(config)
                    Futures.addCallback(
                        startFuture,
                        object : FutureCallback<Void> {
                            override fun onSuccess(result: Void?) {
                                OngoingExerciseService.start(this@MainActivity, 0L, false)
                            }

                            override fun onFailure(t: Throwable) {
                                handleExerciseError(t)
                            }
                        },
                        ContextCompat.getMainExecutor(this@MainActivity)
                    )
                }

                override fun onFailure(t: Throwable) {
                    handleExerciseError(t)
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

    private fun togglePauseResume() {
        if (!isExerciseActive) {
            startExercise()
            return
        }

        val future = if (isPaused) exerciseClient.resumeExercise() else exerciseClient.pauseExercise()
        Futures.addCallback(
            future,
            object : FutureCallback<Void> {
                override fun onSuccess(result: Void?) {
                    isPaused = !isPaused
                    updateUiState()
                    OngoingExerciseService.update(this@MainActivity, lastActiveDurationMs, isPaused)
                }

                override fun onFailure(t: Throwable) {
                    handleExerciseError(t)
                }
            },
            ContextCompat.getMainExecutor(this)
        )
    }

    private fun endExercise() {
        if (!isExerciseActive) return

        isExerciseActive = false
        isPaused = false
        updateUiState()

        val endTime = System.currentTimeMillis()
        val avgHeartRate = if (heartRateCount > 0) heartRateSum / heartRateCount else 0.0
        val summary = ExerciseSessionSummary(
            startTimeEpochMs = sessionStartEpochMs,
            endTimeEpochMs = endTime,
            activeDurationMs = lastActiveDurationMs,
            averageHeartRateBpm = avgHeartRate,
            totalCalories = totalCalories,
            totalDistanceMeters = totalDistanceMeters
        )

        scope.launch {
            repository.saveSession(summary)
        }

        exerciseClient.endExercise()
        exerciseClient.clearUpdateListener(exerciseUpdateListener)
        OngoingExerciseService.stop(this)
    }

    private fun updateHeartRate(metrics: Map<DataType, List<DataPoint>>) {
        val dataPoints = metrics[DataType.HEART_RATE_BPM] ?: return
        val latest = dataPoints.lastOrNull() ?: return
        val bpm = latest.value.asDouble().roundToInt()
        currentHeartRate = bpm
        heartRateSum += bpm
        heartRateCount += 1
    }

    private fun updateCalories(metrics: Map<DataType, List<DataPoint>>) {
        val dataPoints = metrics[DataType.TOTAL_CALORIES] ?: return
        if (dataPoints.isEmpty()) return
        val delta = dataPoints.sumOf { it.value.asDouble() }
        totalCalories += delta
    }

    private fun updateDistance(metrics: Map<DataType, List<DataPoint>>) {
        val dataPoints = metrics[DataType.DISTANCE] ?: return
        if (dataPoints.isEmpty()) return
        val delta = dataPoints.sumOf { it.value.asDouble() }
        totalDistanceMeters += delta
    }

    private fun updateDuration(activeDurationMs: Long) {
        lastActiveDurationMs = activeDurationMs
    }

    private fun updateUiState() {
        val distanceKm = totalDistanceMeters / 1000.0
        uiState = uiState.copy(
            isTracking = isExerciseActive,
            isPaused = isPaused,
            isSupported = isSupported,
            durationMs = lastActiveDurationMs,
            heartRate = currentHeartRate,
            calories = totalCalories.roundToInt(),
            distanceKm = distanceKm,
            laps = lapCount
        )
    }

    private fun resetSessionStats() {
        currentHeartRate = null
        heartRateSum = 0.0
        heartRateCount = 0
        totalCalories = 0.0
        totalDistanceMeters = 0.0
        lastActiveDurationMs = 0L
        lapCount = 1
        updateUiState()
    }

    private fun hasAllPermissions(): Boolean {
        val permissions = requiredPermissions()
        return permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun maybeStartExercise() {
        if (!isSupported || isExerciseActive || startRequested) return
        if (!hasAllPermissions()) return
        startRequested = true
        startExercise()
    }

    private fun handleExerciseError(t: Throwable) {
        val message = if (t is java.util.concurrent.CancellationException) {
            getString(R.string.status_health_services_unavailable)
        } else {
            t.message
        }
        uiState = uiState.copy(statusMessage = message)
    }

    override fun onDestroy() {
        super.onDestroy()
        exerciseClient.clearUpdateListener(exerciseUpdateListener)
        scope.cancel()
    }
}