package com.notifyguard.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat

/**
 * Service chạy nền nhẹ để theo dõi và tự khôi phục whitelist
 * nếu HyperOS / PowerKeeper xóa mất các package quan trọng.
 */
class WhitelistWatchdogService : Service() {

    companion object {
        private const val TAG = "WatchdogService"
        private const val CHANNEL_ID = "notifyguard_watchdog"
        private const val NOTIFICATION_ID = 1001
        private const val CHECK_INTERVAL_MS = 15 * 60 * 1000L // 15 phút

        var isRunning = false
            private set
    }

    private val handler = Handler(Looper.getMainLooper())
    private val checkRunnable = object : Runnable {
        override fun run() {
            checkAndRestoreWhitelist()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        isRunning = true
        startForeground(NOTIFICATION_ID, createNotification())
        handler.removeCallbacks(checkRunnable)
        handler.post(checkRunnable)
        Log.i(TAG, "Watchdog started")
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        handler.removeCallbacks(checkRunnable)
        Log.i(TAG, "Watchdog stopped")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun checkAndRestoreWhitelist() {
        try {
            val resolver = contentResolver
            val current = WhitelistManager.getCurrentWhitelist(resolver)
            val missing = WhitelistManager.IMPORTANT_PACKAGES.filter { it !in current }

            if (missing.isNotEmpty()) {
                Log.w(TAG, "Phát hiện thiếu package trong whitelist: $missing → đang khôi phục")
                WhitelistManager.addPackages(resolver, missing)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi khi kiểm tra whitelist: ${e.message}")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "NotifyGuard Watchdog",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Theo dõi whitelist thông báo Xiaomi"
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("NotifyGuard đang bảo vệ")
            .setContentText("Theo dõi whitelist thông báo Xiaomi")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pending)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
