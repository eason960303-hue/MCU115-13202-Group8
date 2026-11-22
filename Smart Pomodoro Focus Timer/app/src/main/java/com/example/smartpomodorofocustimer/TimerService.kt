package com.example.smartpomodorofocustimer

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.util.Log
import android.widget.Toast
import java.util.Locale
import kotlin.concurrent.thread

class TimerService : Service() {

    private var remainingSeconds = DEFAULT_DURATION_SECONDS
    private var isRunning = false
    private var isPaused = false
    private var timerThread: Thread? = null

    // System BroadcastReceiver for screen-on event (CH13)
    private val systemEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> {
                    if (isRunning && !isPaused) {
                        val minutesLeft = (remainingSeconds + 59) / 60
                        val message = "保持專注！剩 $minutesLeft 分鐘"
                        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
                        Log.d(TAG, "Screen ON detected. Showing focus Toast: $message")
                    }
                }
                Intent.ACTION_HEADSET_PLUG -> {
                    val state = intent.getIntExtra("state", -1)
                    val stateText = if (state == 1) "耳機已插入" else "耳機已拔除"
                    Log.d(TAG, "Headset plug event: $stateText")
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "TimerService onCreate")

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_HEADSET_PLUG)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(systemEventReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(systemEventReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "TimerService onStartCommand")

        val action = intent?.action
        when (action) {
            ACTION_STOP_SERVICE -> {
                stopTimer()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_SERVICE -> {
                pauseTimer()
                return START_NOT_STICKY
            }
            ACTION_RESUME_SERVICE -> {
                resumeTimer()
                return START_NOT_STICKY
            }
        }

        val duration = intent?.getIntExtra(EXTRA_DURATION_SECONDS, DEFAULT_DURATION_SECONDS) ?: DEFAULT_DURATION_SECONDS
        startTimer(duration)

        return START_NOT_STICKY
    }

    private fun startTimer(durationSeconds: Int) {
        if (isRunning) return

        remainingSeconds = durationSeconds
        isRunning = true
        isPaused = false

        timerThread = thread(start = true) {
            try {
                while (isRunning && remainingSeconds >= 0) {
                    if (isPaused) {
                        Thread.sleep(200)
                        continue
                    }

                    val minutes = remainingSeconds / 60
                    val seconds = remainingSeconds % 60
                    val timeString = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

                    broadcastUpdate(timeString, remainingSeconds, isPaused)

                    if (remainingSeconds == 0) {
                        onTimerFinished()
                        break
                    }

                    Thread.sleep(1000)
                    if (!isPaused) {
                        remainingSeconds--
                    }
                }
            } catch (e: InterruptedException) {
                Log.d(TAG, "Timer thread interrupted")
            }
        }
    }

    private fun pauseTimer() {
        if (isRunning && !isPaused) {
            isPaused = true
            Log.d(TAG, "Timer paused at $remainingSeconds seconds")
            val minutes = remainingSeconds / 60
            val seconds = remainingSeconds % 60
            val timeString = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
            broadcastUpdate(timeString, remainingSeconds, isPaused = true)
        }
    }

    private fun resumeTimer() {
        if (isRunning && isPaused) {
            isPaused = false
            Log.d(TAG, "Timer resumed at $remainingSeconds seconds")
            val minutes = remainingSeconds / 60
            val seconds = remainingSeconds % 60
            val timeString = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
            broadcastUpdate(timeString, remainingSeconds, isPaused = false)
        }
    }

    private fun broadcastUpdate(timeString: String, secondsLeft: Int, isPaused: Boolean) {
        val intent = Intent(ACTION_TIMER_UPDATE).apply {
            putExtra(EXTRA_TIME_STR, timeString)
            putExtra(EXTRA_REMAIN_SECONDS, secondsLeft)
            putExtra(EXTRA_IS_PAUSED, isPaused)
            setPackage(packageName)
        }
        sendBroadcast(intent)
        Log.d(TAG, "Broadcasted time: $timeString, isPaused: $isPaused")
    }

    private fun onTimerFinished() {
        isRunning = false
        isPaused = false
        Log.d(TAG, "Timer finished, launching FinishActivity from background")

        val finishIntent = Intent(this, FinishActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(finishIntent)
        stopSelf()
    }

    private fun stopTimer() {
        isRunning = false
        isPaused = false
        timerThread?.interrupt()
        timerThread = null
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "TimerService onDestroy")
        stopTimer()
        try {
            unregisterReceiver(systemEventReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error unregistering system receiver", e)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "TimerService"
        const val ACTION_TIMER_UPDATE = "com.example.smartpomodorofocustimer.TIMER_UPDATE"
        const val ACTION_STOP_SERVICE = "com.example.smartpomodorofocustimer.STOP_SERVICE"
        const val ACTION_PAUSE_SERVICE = "com.example.smartpomodorofocustimer.PAUSE_SERVICE"
        const val ACTION_RESUME_SERVICE = "com.example.smartpomodorofocustimer.RESUME_SERVICE"
        const val EXTRA_TIME_STR = "extra_time_str"
        const val EXTRA_REMAIN_SECONDS = "extra_remain_seconds"
        const val EXTRA_DURATION_SECONDS = "extra_duration_seconds"
        const val EXTRA_IS_PAUSED = "extra_is_paused"
        const val DEFAULT_DURATION_SECONDS = 1500 // 25 minutes
    }
}
