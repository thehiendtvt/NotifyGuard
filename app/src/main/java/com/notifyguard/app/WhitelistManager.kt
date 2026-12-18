package com.notifyguard.app

import android.content.ContentResolver
import android.content.Context
import android.provider.Settings
import android.util.Log

/**
 * Quản lý whitelist MILLET_NO_RESTRICT_APP của Xiaomi/HyperOS.
 * Đây là key hệ thống mà PowerKeeper / Greezer dùng để quyết định
 * app nào được miễn hạn chế nền (no restrict).
 */
object WhitelistManager {

    private const val TAG = "WhitelistManager"
    const val KEY_MILLET_NO_RESTRICT = "MILLET_NO_RESTRICT_APP"

    // Luôn giữ Google Play Services trong whitelist vì hầu hết push đi qua FCM
    private const val GMS_PACKAGE = "com.google.android.gms"

    // Các package quan trọng thường dùng ở Việt Nam
    val IMPORTANT_PACKAGES = listOf(
        "com.zing.zalo",                 // Zalo
        "com.facebook.orca",             // Messenger
        "com.whatsapp",                  // WhatsApp
        "org.telegram.messenger",        // Telegram
        "com.google.android.gms",        // Google Play Services
        "com.facebook.katana",           // Facebook
        "com.viber.voip",                // Viber
        "com.instagram.android"          // Instagram
    )

    /**
     * Đọc danh sách package hiện tại trong MILLET_NO_RESTRICT_APP
     */
    fun getCurrentWhitelist(resolver: ContentResolver): Set<String> {
        return try {
            val value = Settings.System.getString(resolver, KEY_MILLET_NO_RESTRICT)
            if (value.isNullOrBlank()) {
                emptySet()
            } else {
                value.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi đọc whitelist: ${e.message}")
            emptySet()
        }
    }

    /**
     * Ghi danh sách package vào Settings.System
     * @return true nếu thành công
     */
    fun setWhitelist(resolver: ContentResolver, packages: Set<String>): Boolean {
        return try {
            // Luôn đảm bảo có GMS
            val finalSet = packages.toMutableSet().apply {
                add(GMS_PACKAGE)
            }
            val value = finalSet.sorted().joinToString(",")
            Settings.System.putString(resolver, KEY_MILLET_NO_RESTRICT, value)
            Log.i(TAG, "Đã ghi whitelist: $value")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Lỗi ghi whitelist: ${e.message}")
            false
        }
    }

    /**
     * Thêm nhiều package vào whitelist hiện tại
     */
    fun addPackages(resolver: ContentResolver, packagesToAdd: Collection<String>): Boolean {
        val current = getCurrentWhitelist(resolver).toMutableSet()
        current.addAll(packagesToAdd)
        return setWhitelist(resolver, current)
    }

    /**
     * Xóa nhiều package khỏi whitelist (nhưng không bao giờ xóa GMS)
     */
    fun removePackages(resolver: ContentResolver, packagesToRemove: Collection<String>): Boolean {
        val current = getCurrentWhitelist(resolver).toMutableSet()
        packagesToRemove.forEach {
            if (it != GMS_PACKAGE) {
                current.remove(it)
            }
        }
        return setWhitelist(resolver, current)
    }

    /**
     * Kiểm tra xem app có quyền WRITE_SETTINGS chưa
     */
    fun canWriteSettings(context: Context): Boolean {
        return Settings.System.canWrite(context)
    }
}
