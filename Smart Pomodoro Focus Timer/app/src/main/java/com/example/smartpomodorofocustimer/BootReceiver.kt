package com.example.smartpomodorofocustimer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.Toast

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Device booted, initializing daily Pomodoro Focus setup.")
            Toast.makeText(
                context,
                "智慧番茄鐘：裝置重啟完成，準備開始每日學習！",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
