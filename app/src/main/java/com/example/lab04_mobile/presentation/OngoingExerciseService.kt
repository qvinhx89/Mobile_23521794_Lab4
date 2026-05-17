package com.example.lab04_mobile.presentation

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.lab04_mobile.R
import com.example.lab04_mobile.util.DurationFormatter

class OngoingExerciseService : Service() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)
                val paused = intent.getBooleanExtra(EXTRA_IS_PAUSED, false)
                startForeground(NOTIFICATION_ID, buildNotification(durationMs, paused))
            }
            ACTION_UPDATE -> {
                val durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)
                val paused = intent.getBooleanExtra(EXTRA_IS_PAUSED, false)
                val notification = buildNotification(durationMs, paused)
                val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(NOTIFICATION_ID, notification)
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(durationMs: Long, paused: Boolean): Notification {
        val statusText = if (paused) "Paused" else DurationFormatter.formatMinutesSeconds(durationMs)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.ongoing_exercise_title))
            .setContentText(getString(R.string.ongoing_exercise_text))
            .setSubText(statusText)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "ongoing_exercise"
        private const val CHANNEL_NAME = "Ongoing Exercise"
        private const val NOTIFICATION_ID = 2001
        private const val EXTRA_DURATION_MS = "extra_duration_ms"
        private const val EXTRA_IS_PAUSED = "extra_is_paused"

        private const val ACTION_START = "com.example.lab04_mobile.ONGOING_START"
        private const val ACTION_UPDATE = "com.example.lab04_mobile.ONGOING_UPDATE"
        private const val ACTION_STOP = "com.example.lab04_mobile.ONGOING_STOP"

        fun start(context: Context, durationMs: Long, paused: Boolean) {
            val intent = Intent(context, OngoingExerciseService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_DURATION_MS, durationMs)
                putExtra(EXTRA_IS_PAUSED, paused)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun update(context: Context, durationMs: Long, paused: Boolean) {
            val intent = Intent(context, OngoingExerciseService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_DURATION_MS, durationMs)
                putExtra(EXTRA_IS_PAUSED, paused)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OngoingExerciseService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
