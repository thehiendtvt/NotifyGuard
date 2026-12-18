package com.notifyguard.app

import android.graphics.drawable.Drawable

/**
 * Model đơn giản chứa diện một ứng dụng đã cài
 */
data class AppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable?,
    val isSystemApp: Boolean = false,
    val isInWhitelist: Boolean = false,
    val isImportant: Boolean = false
)
