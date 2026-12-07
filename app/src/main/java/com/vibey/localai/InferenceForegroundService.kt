package com.vibey.localai

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PerformanceHintManager
import android.os.PowerManager
import android.os.Process
import androidx.core.app.NotificationCompat

class InferenceForegroundService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var adpfSession: PerformanceHintManager.Session? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createNotificationChannel()
        val notification = NotificationCompat.Builder(this, "vibey_engine")
            .setContentTitle("Vibey Local Engine")
            .setContentText("Running on-device Vulkan inference...")
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(101, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(101, notification)
        }

        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Vibey::InferenceLock").apply {
            acquire(10 * 60 * 1000L)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hintMgr = getSystemService(PerformanceHintManager::class.java)
            adpfSession = hintMgr?.createHintSession(intArrayOf(Process.myTid()), 16_000_000L)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        adpfSession?.close()
        if (wakeLock?.isHeld == true) wakeLock?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "vibey_engine", "Vibey Engine", NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
