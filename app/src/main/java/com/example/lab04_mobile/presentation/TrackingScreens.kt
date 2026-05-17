package com.example.lab04_mobile.presentation

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.example.lab04_mobile.R
import com.example.lab04_mobile.util.DurationFormatter

private val BackgroundColor = Color.Black
private val AccentOrange = Color(0xFFFF9800)
private val MutedGray = Color(0xFF9E9E9E)

@Composable
fun HealthMeasureScreen(
    uiState: ExerciseUiState,
    onEnd: () -> Unit,
    onPauseResume: () -> Unit,
) {
    when (uiState.screen) {
        ExerciseUiState.Screen.TRACKING -> {
            TrackingScreen(uiState = uiState, onEnd = onEnd, onPauseResume = onPauseResume)
        }
        ExerciseUiState.Screen.ERROR -> {
            ErrorScreen()
        }
    }
}

@Composable
private fun TrackingScreen(
    uiState: ExerciseUiState,
    onEnd: () -> Unit,
    onPauseResume: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        StatusMessage(uiState = uiState)
        TimerRow(durationMs = uiState.durationMs)

        MetricsGrid(uiState = uiState)

        ActionButtons(
            isPaused = uiState.isPaused,
            isSupported = uiState.isSupported,
            onEnd = onEnd,
            onPauseResume = onPauseResume
        )
    }
}

@Composable
private fun StatusMessage(uiState: ExerciseUiState) {
    val message = uiState.statusMessage
    if (message.isNullOrBlank()) return

    Text(
        text = message,
        color = MutedGray,
        fontSize = 11.sp
    )
}

@Composable
private fun TimerRow(durationMs: Long) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = DurationFormatter.formatMinutesSeconds(durationMs),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MetricsGrid(uiState: ExerciseUiState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricTile(
                icon = Icons.Default.Favorite,
                label = uiState.heartRate?.toString() ?: "--",
            )
            MetricTile(
                icon = Icons.Default.LocalFireDepartment,
                label = "${uiState.calories} cal",
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricTile(
                icon = Icons.Default.ShowChart,
                label = String.format(Locale.US, "%.2fkm", uiState.distanceKm),
            )
            MetricTile(
                icon = Icons.Default.Loop,
                label = uiState.laps.toString(),
            )
        }
    }
}

@Composable
private fun MetricTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ActionButtons(
    isPaused: Boolean,
    isSupported: Boolean,
    onEnd: () -> Unit,
    onPauseResume: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onEnd,
            enabled = isSupported,
            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
            shape = RoundedCornerShape(50),
            modifier = Modifier.width(96.dp)
        ) {
            Text(
                text = stringResource(R.string.button_end),
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
        Button(
            onClick = onPauseResume,
            enabled = isSupported,
            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
            shape = RoundedCornerShape(50),
            modifier = Modifier.width(96.dp)
        ) {
            Text(
                text = stringResource(if (isPaused) R.string.button_resume else R.string.button_pause),
                color = Color.Black,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ErrorScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.exercise_sample_title),
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .size(56.dp)
                .background(MutedGray, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.exercise_not_available),
            color = MutedGray,
            fontSize = 12.sp
        )
    }
}
