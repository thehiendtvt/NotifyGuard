package com.notifyguard.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lấy danh sách ứng dụng đã cài trên máy
 */
class AppRepository(private val context: Context) {

    suspend fun getInstalledApps(whitelist: Set<String>): List<AppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val packages = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        packages
            .filter { appInfo ->
                // Chỉ lấy app có icon launcher (user-facing apps)
                pm.getLaunchIntentForPackage(appInfo.packageName) != null ||
                        WhitelistManager.IMPORTANT_PACKAGES.contains(appInfo.packageName)
            }
            .map { appInfo ->
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val name = try {
                    pm.getApplicationLabel(appInfo).toString()
                } catch (e: Exception) {
                    appInfo.packageName
                }
                val icon = try {
                    pm.getApplicationIcon(appInfo)
                } catch (e: Exception) {
                    null
                }
                AppInfo(
                    packageName = appInfo.packageName,
                    appName = name,
                    icon = icon,
                    isSystemApp = isSystem,
                    isInWhitelist = whitelist.contains(appInfo.packageName),
                    isImportant = WhitelistManager.IMPORTANT_PACKAGES.contains(appInfo.packageName)
                )
            }
            .sortedWith(
                compareByDescending<AppInfo> { it.isImportant }
                    .thenByDescending { it.isInWhitelist }
                    .thenBy { it.appName.lowercase() }
            )
    }
}
