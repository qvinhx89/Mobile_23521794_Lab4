package com.example.lab04_mobile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.example.lab04_mobile.R
import com.example.lab04_mobile.util.DurationFormatter
import java.util.Locale

// --- Colour palette -----------------------------------------------------------
private val NavyDeep    = Color(0xFF0B0F1A)
private val NavySurface = Color(0xFF131929)
private val CyanAccent  = Color(0xFF00E5FF)
private val TealMint    = Color(0xFF1DE9B6)
private val TextMuted   = Color(0xFF78909C)
private val TextSec     = Color(0xFFB0BEC5)

private val ZoneRest    = Color(0xFF69F0AE)
private val ZoneFatBurn = Color(0xFFFFEE58)
private val ZoneCardio  = Color(0xFFFFA726)
private val ZonePeak    = Color(0xFFFF5252)

// --- Root entry ---------------------------------------------------------------

@Composable
fun HealthMeasureScreen(
    uiState: ExerciseUiState,
    onStart: () -> Unit,
    onEnd: () -> Unit,
    onPauseResume: () -> Unit,
) {
    when (uiState.screen) {
        ExerciseUiState.Screen.READY    -> ReadyScreen(uiState = uiState, onStart = onStart)
        ExerciseUiState.Screen.TRACKING -> TrackingScreen(
            uiState = uiState, onEnd = onEnd, onPauseResume = onPauseResume
        )
        ExerciseUiState.Screen.ERROR    -> ErrorScreen()
    }
}

// --- Ready screen -------------------------------------------------------------

@Composable
private fun ReadyScreen(
    uiState: ExerciseUiState,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.app_title),
            color = CyanAccent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = exerciseIcon(uiState.exerciseTypeName),
                contentDescription = null,
                tint = TealMint,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = uiState.exerciseTypeName,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        PersonalBestRow(uiState = uiState)

        if (!uiState.statusMessage.isNullOrBlank()) {
            Text(
                text = uiState.statusMessage,
                color = ZonePeak,
                fontSize = 9.sp,
                textAlign = TextAlign.Center,
            )
        }

        Button(
            onClick = onStart,
            enabled = uiState.isSupported,
            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth(0.65f),
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = NavyDeep,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.button_start),
                color = NavyDeep,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun PersonalBestRow(uiState: ExerciseUiState) {
    val hasRecord = uiState.bestDistanceKm > 0f || uiState.bestCalories > 0

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(NavySurface, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!hasRecord) {
            Text(
                text = stringResource(R.string.ready_no_record),
                color = TextMuted,
                fontSize = 10.sp,
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MiniStat(
                    icon = Icons.Default.SignalCellularAlt,
                    value = String.format(Locale.US, "%.1f", uiState.bestDistanceKm),
                    unit = "km",
                )
                MiniStat(
                    icon = Icons.Default.LocalFireDepartment,
                    value = "${uiState.bestCalories}",
                    unit = "kcal",
                )
                MiniStat(
                    icon = Icons.Default.Schedule,
                    value = DurationFormatter.formatMinutesSeconds(uiState.bestDurationMs),
                    unit = "",
                )
            }
        }
    }
}

@Composable
private fun MiniStat(icon: ImageVector, value: String, unit: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = null, tint = TealMint, modifier = Modifier.size(11.dp))
        Spacer(Modifier.width(3.dp))
        Text(text = value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        if (unit.isNotEmpty()) {
            Spacer(Modifier.width(1.dp))
            Text(text = unit, color = TextMuted, fontSize = 9.sp)
        }
    }
}

// --- Tracking screen ----------------------------------------------------------

@Composable
private fun TrackingScreen(
    uiState: ExerciseUiState,
    onEnd: () -> Unit,
    onPauseResume: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        ExerciseHeader(uiState = uiState)
        HeartRateCenter(uiState = uiState)
        CompactMetrics(uiState = uiState)
        ExerciseButtons(uiState = uiState, onEnd = onEnd, onPauseResume = onPauseResume)
    }
}

@Composable
private fun ExerciseHeader(uiState: ExerciseUiState) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = exerciseIcon(uiState.exerciseTypeName),
            contentDescription = null,
            tint = TealMint,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = uiState.exerciseTypeName,
            color = TextSec,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
        if (uiState.isPaused) {
            Spacer(Modifier.width(6.dp))
            Text(text = "· PAUSED", color = ZoneCardio, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HeartRateCenter(uiState: ExerciseUiState) {
    val zoneColor = heartRateZoneColor(uiState.heartRateZone)

    Box(
        modifier = Modifier
            .size(72.dp)
            .border(width = 2.dp, color = zoneColor.copy(alpha = 0.5f), shape = CircleShape)
            .background(NavySurface, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = null,
                tint = zoneColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = uiState.heartRate?.toString() ?: "--",
                color = zoneColor,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 24.sp,
            )
            Text(
                text = stringResource(R.string.label_heart_rate),
                color = TextMuted,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
private fun CompactMetrics(uiState: ExerciseUiState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MetricChip(
                icon = Icons.Default.LocalFireDepartment,
                value = "${uiState.calories}",
                unit = stringResource(R.string.label_calories),
                tint = ZoneCardio,
            )
            MetricChip(
                icon = Icons.Default.SignalCellularAlt,
                value = String.format(Locale.US, "%.2f", uiState.distanceKm),
                unit = stringResource(R.string.label_distance),
                tint = CyanAccent,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            MetricChip(
                icon = Icons.Default.Schedule,
                value = DurationFormatter.formatMinutesSeconds(uiState.durationMs),
                unit = "",
                tint = TealMint,
            )
            MetricChip(
                icon = Icons.Default.Loop,
                value = "${uiState.laps}",
                unit = stringResource(R.string.label_laps),
                tint = TextSec,
            )
        }
    }
}

@Composable
private fun MetricChip(icon: ImageVector, value: String, unit: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(NavySurface, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(text = value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        if (unit.isNotEmpty()) {
            Spacer(Modifier.width(2.dp))
            Text(text = unit, color = TextMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun ExerciseButtons(
    uiState: ExerciseUiState,
    onEnd: () -> Unit,
    onPauseResume: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(
            onClick = onEnd,
            enabled = uiState.isSupported,
            colors = ButtonDefaults.buttonColors(containerColor = ZonePeak.copy(alpha = 0.85f)),
            shape = CircleShape,
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Stop,
                contentDescription = stringResource(R.string.button_stop),
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
        }
        Button(
            onClick = onPauseResume,
            enabled = uiState.isSupported,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (uiState.isPaused) CyanAccent else NavySurface,
            ),
            shape = CircleShape,
            modifier = Modifier
                .size(44.dp)
                .border(1.5.dp, CyanAccent, CircleShape),
        ) {
            Icon(
                imageVector = if (uiState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = stringResource(
                    if (uiState.isPaused) R.string.button_resume else R.string.button_pause,
                ),
                tint = if (uiState.isPaused) NavyDeep else CyanAccent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

// --- Error screen -------------------------------------------------------------

@Composable
private fun ErrorScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NavyDeep)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = ZonePeak,
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.exercise_not_available),
            color = TextMuted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// --- Helpers ------------------------------------------------------------------

private fun exerciseIcon(typeName: String): ImageVector = when {
    typeName.contains("Walk", ignoreCase = true) -> Icons.AutoMirrored.Filled.DirectionsWalk
    typeName.contains("Run",  ignoreCase = true) -> Icons.AutoMirrored.Filled.DirectionsRun
    else                                          -> Icons.Default.FitnessCenter
}

private fun heartRateZoneColor(zone: ExerciseUiState.HeartRateZone): Color = when (zone) {
    ExerciseUiState.HeartRateZone.REST     -> ZoneRest
    ExerciseUiState.HeartRateZone.FAT_BURN -> ZoneFatBurn
    ExerciseUiState.HeartRateZone.CARDIO   -> ZoneCardio
    ExerciseUiState.HeartRateZone.PEAK     -> ZonePeak
}
