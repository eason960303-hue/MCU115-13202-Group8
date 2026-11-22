package com.example.smartpomodorofocustimer

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var tvTimer: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnStart: Button
    private lateinit var btnPause: Button
    private lateinit var btnStop: Button

    private var isReceiverRegistered = false
    private var isPaused = false

    // Dynamic BroadcastReceiver to listen for custom TIMER_UPDATE from TimerService (CH13)
    private val timerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == TimerService.ACTION_TIMER_UPDATE) {
                val timeString = intent.getStringExtra(TimerService.EXTRA_TIME_STR) ?: "25:00"
                val paused = intent.getBooleanExtra(TimerService.EXTRA_IS_PAUSED, false)
                isPaused = paused

                tvTimer.text = timeString
                if (isPaused) {
                    tvStatus.text = getString(R.string.status_paused)
                    btnPause.text = getString(R.string.btn_resume)
                } else {
                    tvStatus.text = getString(R.string.status_focusing)
                    btnPause.text = getString(R.string.btn_pause)
                }
                Log.d(TAG, "Received TIMER_UPDATE: $timeString, isPaused: $isPaused")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tvTimer = findViewById(R.id.tvTimer)
        tvStatus = findViewById(R.id.tvStatus)
        btnStart = findViewById(R.id.btnStart)
        btnPause = findViewById(R.id.btnPause)
        btnStop = findViewById(R.id.btnStop)

        requestNotificationPermission()

        btnStart.setOnClickListener {
            startFocusSession()
        }

        btnPause.setOnClickListener {
            togglePauseSession()
        }

        btnStop.setOnClickListener {
            stopFocusSession()
        }
    }

    private fun startFocusSession() {
        Log.d(TAG, "Starting focus session")

        registerTimerReceiver()
        isPaused = false
        btnPause.text = getString(R.string.btn_pause)

        val serviceIntent = Intent(this, TimerService::class.java).apply {
            putExtra(TimerService.EXTRA_DURATION_SECONDS, 1500) // 25 minutes
        }
        startService(serviceIntent)

        tvStatus.text = getString(R.string.status_focusing)
    }

    private fun togglePauseSession() {
        if (!isReceiverRegistered) return

        if (isPaused) {
            Log.d(TAG, "Resuming focus session")
            val resumeIntent = Intent(this, TimerService::class.java).apply {
                action = TimerService.ACTION_RESUME_SERVICE
            }
            startService(resumeIntent)

            isPaused = false
            btnPause.text = getString(R.string.btn_pause)
            tvStatus.text = getString(R.string.status_focusing)
        } else {
            Log.d(TAG, "Pausing focus session")
            val pauseIntent = Intent(this, TimerService::class.java).apply {
                action = TimerService.ACTION_PAUSE_SERVICE
            }
            startService(pauseIntent)

            isPaused = true
            btnPause.text = getString(R.string.btn_resume)
            tvStatus.text = getString(R.string.status_paused)
        }
    }

    private fun stopFocusSession() {
        Log.d(TAG, "Stopping focus session")

        val stopIntent = Intent(this, TimerService::class.java).apply {
            action = TimerService.ACTION_STOP_SERVICE
        }
        startService(stopIntent)

        unregisterTimerReceiver()
        isPaused = false
        btnPause.text = getString(R.string.btn_pause)

        tvTimer.text = getString(R.string.initial_time)
        tvStatus.text = getString(R.string.status_stopped)
    }

    private fun registerTimerReceiver() {
        if (!isReceiverRegistered) {
            val filter = IntentFilter(TimerService.ACTION_TIMER_UPDATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(timerReceiver, filter, RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(timerReceiver, filter)
            }
            isReceiverRegistered = true
            Log.d(TAG, "Registered timerReceiver")
        }
    }

    private fun unregisterTimerReceiver() {
        if (isReceiverRegistered) {
            try {
                unregisterReceiver(timerReceiver)
            } catch (e: Exception) {
                Log.e(TAG, "Error unregistering timerReceiver", e)
            }
            isReceiverRegistered = false
            Log.d(TAG, "Unregistered timerReceiver")
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_CODE_NOTIFICATION
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterTimerReceiver()
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val REQUEST_CODE_NOTIFICATION = 1001
    }
}
