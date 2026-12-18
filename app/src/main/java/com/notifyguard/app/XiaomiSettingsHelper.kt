package com.notifyguard.app

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast

/**
 * Helper mở các trang cài đặt đặc thù của Xiaomi / HyperOS
 */
object XiaomiSettingsHelper {

    /**
     * Mở trang App info của một package
     */
    fun openAppInfo(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Không mở được App info", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Cố gắng mở trang Battery saver / No restrictions của Xiaomi
     */
    fun openBatterySaver(context: Context, packageName: String) {
        // Thử nhiều Intent phổ biến trên MIUI / HyperOS
        val intents = listOf(
            // HyperOS / MIUI mới
            Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.powercenter.PowerSettings"
                )
                putExtra("package_name", packageName)
                putExtra("packageName", packageName)
            },
            Intent("miui.intent.action.POWER_HIDE_MODE_APP_LIST").apply {
                putExtra("package_name", packageName)
            },
            Intent().apply {
                setClassName(
                    "com.miui.powerkeeper",
                    "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                )
                putExtra("package_name", packageName)
                putExtra("package_label", packageName)
            },
            // Fallback: App info
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
        )

        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (e: Exception) {
                // thử cái tiếp theo
            }
        }
        Toast.makeText(context, "Không tìm thấy trang Battery saver", Toast.LENGTH_SHORT).show()
    }

    /**
     * Cố gắng mở trang Autostart của Xiaomi
     */
    fun openAutostart(context: Context) {
        val intents = listOf(
            Intent().apply {
                component = ComponentName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            },
            Intent("miui.intent.action.OP_AUTO_START").apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            },
            Intent().apply {
                setClassName(
                    "com.miui.securitycenter",
                    "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            },
            // Fallback
            Intent(Settings.ACTION_APPLICATION_SETTINGS)
        )

        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            } catch (e: Exception) {
                // tiếp tục
            }
        }
        Toast.makeText(context, "Không tìm thấy trang Autostart", Toast.LENGTH_SHORT).show()
    }

    /**
     * Mở trang cấp quyền WRITE_SETTINGS
     */
    fun openWriteSettingsPermission(context: Context) {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback cũ hơn
            try {
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            } catch (e2: Exception) {
                Toast.makeText(context, "Không mở được trang quyền", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
