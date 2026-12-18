package com.notifyguard.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.lifecycleScope
import com.notifyguard.app.ui.AppListScreen
import com.notifyguard.app.ui.theme.NotifyGuardTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var appRepository: AppRepository

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        // Sau khi quay lại từ trang quyền
        checkPermissionAndRefresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appRepository = AppRepository(this)

        setContent {
            NotifyGuardTheme {
                var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
                var isLoading by remember { mutableStateOf(true) }
                var hasWritePermission by remember { mutableStateOf(false) }
                var selectedPackages by remember { mutableStateOf(setOf<String>()) }
                var isWatchdogRunning by remember { mutableStateOf(WhitelistWatchdogService.isRunning) }

                fun loadApps() {
                    lifecycleScope.launch {
                        isLoading = true
                        hasWritePermission = WhitelistManager.canWriteSettings(this@MainActivity)
                        val whitelist = WhitelistManager.getCurrentWhitelist(contentResolver)
                        apps = appRepository.getInstalledApps(whitelist)
                        isLoading = false
                    }
                }

                LaunchedEffect(Unit) {
                    loadApps()
                }

                AppListScreen(
                    apps = apps,
                    isLoading = isLoading,
                    hasWritePermission = hasWritePermission,
                    selectedPackages = selectedPackages,
                    onToggleSelect = { pkg ->
                        selectedPackages = if (selectedPackages.contains(pkg)) {
                            selectedPackages - pkg
                        } else {
                            selectedPackages + pkg
                        }
                    },
                    onSelectAllImportant = {
                        val important = apps
                            .filter { it.isImportant }
                            .map { it.packageName }
                            .toSet()
                        selectedPackages = selectedPackages + important
                    },
                    onAddToWhitelist = {
                        if (!hasWritePermission) {
                            Toast.makeText(this, "Chưa có quyền WRITE_SETTINGS", Toast.LENGTH_SHORT).show()
                            return@AppListScreen
                        }
                        val success = WhitelistManager.addPackages(contentResolver, selectedPackages)
                        if (success) {
                            Toast.makeText(
                                this,
                                "Đã thêm ${selectedPackages.size} app vào whitelist",
                                Toast.LENGTH_SHORT
                            ).show()
                            selectedPackages = emptySet()
                            loadApps()
                        } else {
                            Toast.makeText(this, "Ghi whitelist thất bại", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRemoveFromWhitelist = {
                        if (!hasWritePermission) {
                            Toast.makeText(this, "Chưa có quyền WRITE_SETTINGS", Toast.LENGTH_SHORT).show()
                            return@AppListScreen
                        }
                        val success = WhitelistManager.removePackages(contentResolver, selectedPackages)
                        if (success) {
                            Toast.makeText(
                                this,
                                "Đã xóa khỏi whitelist",
                                Toast.LENGTH_SHORT
                            ).show()
                            selectedPackages = emptySet()
                            loadApps()
                        } else {
                            Toast.makeText(this, "Xóa thất bại", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onRefresh = { loadApps() },
                    onRequestPermission = {
                        XiaomiSettingsHelper.openWriteSettingsPermission(this)
                    },
                    isWatchdogRunning = isWatchdogRunning,
                    onToggleWatchdog = {
                        if (isWatchdogRunning) {
                            stopService(Intent(this, WhitelistWatchdogService::class.java))
                            isWatchdogRunning = false
                            Toast.makeText(this, "Đã tắt Watchdog", Toast.LENGTH_SHORT).show()
                        } else {
                            val intent = Intent(this, WhitelistWatchdogService::class.java)
                            startForegroundService(intent)
                            isWatchdogRunning = true
                            Toast.makeText(this, "Đã bật Watchdog", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }
    }

    private fun checkPermissionAndRefresh() {
        // Gọi lại load nếu cần
    }

    override fun onResume() {
        super.onResume()
        // Có thể refresh permission state ở đây
    }
}
