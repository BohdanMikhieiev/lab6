package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import android.content.pm.ServiceInfo
import android.os.Build

class TimerService : Service() {

    companion object {
        const val CHANNEL_ID = "timer_channel"
        const val NOTIFICATION_ID = 1
        const val ACTION_START = "START"
        const val ACTION_STOP = "STOP"
        const val EXTRA_SECONDS = "EXTRA_SECONDS"
        const val BROADCAST_TICK = "TIMER_TICK"
        const val EXTRA_TIME_LEFT = "TIME_LEFT"
    }

    private var countDownTimer: CountDownTimer? = null
    private var notificationManager: NotificationManager? = null

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        android.util.Log.d("TimerService", "onStartCommand: action=${intent?.action}")
        when (intent?.action) {
            ACTION_START -> {
                val seconds = intent.getLongExtra(EXTRA_SECONDS, 0)
                android.util.Log.d("TimerService", "Starting timer for $seconds seconds")
                countDownTimer?.cancel()
                startTimer(seconds)
            }
            ACTION_STOP -> {
                stopTimer()
            }
        }
        return START_NOT_STICKY
    }

    private fun startTimer(totalSeconds: Long) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(totalSeconds),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification(totalSeconds))
        }

        countDownTimer = object : CountDownTimer(totalSeconds * 1000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = millisUntilFinished / 1000
                notificationManager?.notify(NOTIFICATION_ID, buildNotification(secondsLeft))
                val broadcastIntent = Intent(BROADCAST_TICK).apply {
                    putExtra(EXTRA_TIME_LEFT, secondsLeft)
                    setPackage(packageName)
                }
                sendBroadcast(broadcastIntent)
            }

            override fun onFinish() {
                notificationManager?.notify(NOTIFICATION_ID, buildFinishedNotification())
                val broadcastIntent = Intent(BROADCAST_TICK).apply {
                    putExtra(EXTRA_TIME_LEFT, 0L)
                    setPackage(packageName)
                }
                sendBroadcast(broadcastIntent)
                stopSelf()
            }
        }.start()
    }

    private fun stopTimer() {
        countDownTimer?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(secondsLeft: Long) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Таймер")
            .setContentText("Залишилось: ${formatTime(secondsLeft)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(pendingMainIntent())
            .build()

    private fun buildFinishedNotification() =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Таймер")
            .setContentText("Час вийшов!")
            .setContentIntent(pendingMainIntent())
            .build()

    private fun pendingMainIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Таймер", NotificationManager.IMPORTANCE_LOW)
        notificationManager?.createNotificationChannel(channel)
    }

    private fun formatTime(seconds: Long): String {
        val m = seconds / 60
        val s = seconds % 60
        return "%02d:%02d".format(m, s)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}