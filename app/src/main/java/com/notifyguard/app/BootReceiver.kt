package com.notifyguard.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Tự khởi động lại Watchdog Service sau khi máy khởi động lại
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i("BootReceiver", "Boot completed → khởi động lại Watchdog nếu cần")
            // Có thể kiểm tra SharedPreferences để quyết định có tự bật hay không
            // Hiện tại để đơn giản, người dùng tự bật trong app
        }
    }
}
