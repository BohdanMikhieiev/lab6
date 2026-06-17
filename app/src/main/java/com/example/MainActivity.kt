package com.example

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvTimer: TextView
    private lateinit var etMinutes: EditText
    private lateinit var etSeconds: EditText

    private var totalSeconds = 0L

    private val tickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val secondsLeft = intent?.getLongExtra(TimerService.EXTRA_TIME_LEFT, 0) ?: 0
            tvTimer.text = formatTime(secondsLeft)
        }
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvTimer = findViewById(R.id.tvTimer)
        etMinutes = findViewById(R.id.etMinutes)
        etSeconds = findViewById(R.id.etSeconds)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        findViewById<Button>(R.id.btnStart).setOnClickListener {
            val minutes = etMinutes.text.toString().toLongOrNull() ?: 0
            val seconds = etSeconds.text.toString().toLongOrNull() ?: 0
            totalSeconds = minutes * 60 + seconds
            if (totalSeconds > 0) {
                tvTimer.text = formatTime(totalSeconds)
                startTimerService(totalSeconds)
            }
        }

        findViewById<Button>(R.id.btnStop).setOnClickListener {
            stopTimerService()
        }

        findViewById<Button>(R.id.btnReset).setOnClickListener {
            stopTimerService()
            tvTimer.text = "00:00"
            etMinutes.text.clear()
            etSeconds.text.clear()
        }
    }

    override fun onResume() {
        super.onResume()
        registerReceiver(tickReceiver, IntentFilter(TimerService.BROADCAST_TICK),
            RECEIVER_NOT_EXPORTED)
    }

    override fun onPause() {
        super.onPause()
        unregisterReceiver(tickReceiver)
    }

    private fun startTimerService(seconds: Long) {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_START
            putExtra(TimerService.EXTRA_SECONDS, seconds)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopTimerService() {
        val intent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_STOP
        }
        startService(intent)
    }

    private fun formatTime(seconds: Long): String {
        val m = seconds / 60
        val s = seconds % 60
        return "%02d:%02d".format(m, s)
    }
}