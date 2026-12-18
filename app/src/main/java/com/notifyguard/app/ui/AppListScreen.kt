package com.notifyguard.app.ui

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.notifyguard.app.AppInfo
import com.notifyguard.app.WhitelistManager
import com.notifyguard.app.XiaomiSettingsHelper
import com.notifyguard.app.WhitelistWatchdogService
import android.content.Intent
import android.provider.Settings
import androidx.compose.material3.ExperimentalMaterial3Api

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppListScreen(
    apps: List<AppInfo>,
    isLoading: Boolean,
    hasWritePermission: Boolean,
    selectedPackages: Set<String>,
    onToggleSelect: (String) -> Unit,
    onSelectAllImportant: () -> Unit,
    onAddToWhitelist: () -> Unit,
    onRemoveFromWhitelist: () -> Unit,
    onRefresh: () -> Unit,
    onRequestPermission: () -> Unit,
    isWatchdogRunning: Boolean,
    onToggleWatchdog: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showGuide by remember { mutableStateOf(false) }

    val filteredApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
                    it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("NotifyGuard", fontWeight = FontWeight.Bold)
                        Text(
                            "Bảo vệ thông báo Xiaomi / HyperOS",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showGuide = true }) {
                        Icon(Icons.Default.HelpOutline, contentDescription = "Hướng dẫn")
                    }
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Làm mới")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        bottomBar = {
            if (selectedPackages.isNotEmpty()) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAddToWhitelist,
                            modifier = Modifier.weight(1f),
                            enabled = hasWritePermission
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Thêm (${selectedPackages.size})")
                        }
                        OutlinedButton(
                            onClick = onRemoveFromWhitelist,
                            modifier = Modifier.weight(1f),
                            enabled = hasWritePermission
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Xóa")
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Cảnh báo quyền
            if (!hasWritePermission) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "⚠️ Chưa có quyền ghi Settings",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Cần cấp quyền \"Modify system settings\" để app có thể thêm package vào whitelist Millet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = onRequestPermission) {
                            Text("Cấp quyền ngay")
                        }
                    }
                }
            }

            // Thanh tìm kiếm + nút chọn quan trọng
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Tìm app...") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Xóa")
                            }
                        }
                    }
                )
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(onClick = onSelectAllImportant) {
                    Text("Chọn quan trọng")
                }
            }

            // Watchdog toggle
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (isWatchdogRunning) Icons.Default.Shield else Icons.Default.ShieldMoon,
                        contentDescription = null,
                        tint = if (isWatchdogRunning) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Watchdog tự bảo vệ", fontWeight = FontWeight.Medium)
                        Text(
                            if (isWatchdogRunning) "Đang chạy – tự khôi phục whitelist mỗi 15 phút"
                            else "Tắt – HyperOS có thể xóa whitelist bất kỳ lúc nào",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Switch(
                        checked = isWatchdogRunning,
                        onCheckedChange = { onToggleWatchdog() }
                    )
                }
            }

            // Danh sách app
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        AppItem(
                            app = app,
                            isSelected = selectedPackages.contains(app.packageName),
                            onToggle = { onToggleSelect(app.packageName) },
                            onOpenBattery = {
                                XiaomiSettingsHelper.openBatterySaver(context, app.packageName)
                            },
                            onOpenAppInfo = {
                                XiaomiSettingsHelper.openAppInfo(context, app.packageName)
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialog hướng dẫn
    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            title = { Text("Hướng dẫn sử dụng") },
            text = {
                Column {
                    Text("1. Cấp quyền \"Modify system settings\" cho app này.")
                    Spacer(Modifier.height(8.dp))
                    Text("2. Chọn các app quan trọng (Zalo, Messenger...) hoặc nhấn \"Chọn quan trọng\".")
                    Spacer(Modifier.height(8.dp))
                    Text("3. Nhấn \"Thêm\" để đưa vào whitelist Millet (MILLET_NO_RESTRICT_APP).")
                    Spacer(Modifier.height(8.dp))
                    Text("4. Vẫn nên làm thêm thủ công:")
                    Text("   • App info → Battery saver → No restrictions")
                    Text("   • Bật Autostart")
                    Text("   • Khóa app trong Recent apps")
                    Spacer(Modifier.height(8.dp))
                    Text("5. Bật Watchdog để tự khôi phục nếu hệ thống xóa whitelist.")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Lưu ý: App này không cần root. Hoạt động tốt nhất trên HyperOS / MIUI.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuide = false }) {
                    Text("Đã hiểu")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    XiaomiSettingsHelper.openAutostart(context)
                }) {
                    Text("Mở Autostart")
                }
            }
        )
    }
}

@Composable
fun AppItem(
    app: AppInfo,
    isSelected: Boolean,
    onToggle: () -> Unit,
    onOpenBattery: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() },
        colors = CardDefaults.cardColors(
            containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                app.isInWhitelist -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() }
            )

            // Icon
            AppIcon(app.icon)

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.appName,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (app.isImportant) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiary
                        ) {
                            Text(
                                "Quan trọng",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onTertiary
                            )
                        }
                    }
                    if (app.isInWhitelist) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Text(
                                "Đã whitelist",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Nút nhanh
            IconButton(onClick = onOpenBattery) {
                Icon(
                    Icons.Default.BatteryChargingFull,
                    contentDescription = "Battery saver",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onOpenAppInfo) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = "App info"
                )
            }
        }
    }
}

@Composable
fun AppIcon(drawable: Drawable?) {
    if (drawable != null) {
        val bitmap = remember(drawable) {
            try {
                drawable.toBitmap(96, 96).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
            return
        }
    }
    // Fallback
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Default.Android, contentDescription = null)
    }
}
