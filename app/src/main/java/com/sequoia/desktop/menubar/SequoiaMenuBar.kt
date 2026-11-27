package com.sequoia.desktop.menubar

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sequoia.desktop.core.model.InternalAppType
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import com.sequoia.desktop.systemintegration.AndroidSystemBridge
import com.sequoia.desktop.systemintegration.RealSystemStatus
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SequoiaMenuBar(
    activeWindowTitle: String,
    systemStatus: RealSystemStatus,
    onOpenInternalApp: (InternalAppType) -> Unit,
    onCreateNewFolder: () -> Unit,
    onArrangeDesktopIcons: () -> Unit,
    onToggleLaunchpad: () -> Unit,
    onToggleSpotlight: () -> Unit,
    onToggleControlCenter: () -> Unit,
    onToggleTheme: () -> Unit,
    onMinimizeActiveWindow: () -> Unit,
    onMaximizeActiveWindow: () -> Unit,
    onCloseActiveWindow: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalSequoiaColors.current

    var expandedMenu by remember { mutableStateOf<String?>(null) }
    var clockText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val formatter = SimpleDateFormat("EEE d MMM  HH:mm", Locale("ru"))
        while (true) {
            clockText = formatter.format(Date()).replaceFirstChar { it.uppercase() }
            delay(10000)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(colors.glassSurface)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left side: Decorative Apple symbol + Sequoia Desktop + Interactive Menus
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Decorative Apple symbol menu
            Box {
                Text(
                    text = "",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier.clickable { expandedMenu = if (expandedMenu == "APPLE") null else "APPLE" }
                )
                DropdownMenu(
                    expanded = expandedMenu == "APPLE",
                    onDismissRequest = { expandedMenu = null }
                ) {
                    DropdownMenuItem(
                        text = { Text("Об этом Mac (Lenovo Tab M11)") },
                        onClick = { expandedMenu = null; onOpenInternalApp(InternalAppType.ABOUT_MAC) }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("System Settings...") },
                        onClick = { expandedMenu = null; onOpenInternalApp(InternalAppType.SETTINGS) }
                    )
                    DropdownMenuItem(
                        text = { Text("Настройки Android...") },
                        onClick = { expandedMenu = null; AndroidSystemBridge.openAndroidSettings(context) }
                    )
                    DropdownMenuItem(
                        text = { Text("Выбор домашнего экрана...") },
                        onClick = { expandedMenu = null; AndroidSystemBridge.openHomeLauncherSettings(context) }
                    )
                }
            }

            Text(
                text = activeWindowTitle.ifBlank { "Sequoia Desktop" },
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            // File menu
            Box {
                Text(
                    text = "File",
                    color = colors.textPrimary.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { expandedMenu = if (expandedMenu == "FILE") null else "FILE" }
                )
                DropdownMenu(expanded = expandedMenu == "FILE", onDismissRequest = { expandedMenu = null }) {
                    DropdownMenuItem(
                        text = { Text("Новое окно Finder") },
                        onClick = { expandedMenu = null; onOpenInternalApp(InternalAppType.FINDER) }
                    )
                    DropdownMenuItem(
                        text = { Text("Новая папка на рабочем столе") },
                        onClick = { expandedMenu = null; onCreateNewFolder() }
                    )
                    DropdownMenuItem(
                        text = { Text("Новая заметка") },
                        onClick = { expandedMenu = null; onOpenInternalApp(InternalAppType.NOTES) }
                    )
                }
            }

            // Edit menu
            Box {
                Text(
                    text = "Edit",
                    color = colors.textPrimary.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { expandedMenu = if (expandedMenu == "EDIT") null else "EDIT" }
                )
                DropdownMenu(expanded = expandedMenu == "EDIT", onDismissRequest = { expandedMenu = null }) {
                    DropdownMenuItem(
                        text = { Text("Упорядочить иконки") },
                        onClick = { expandedMenu = null; onArrangeDesktopIcons() }
                    )
                    DropdownMenuItem(
                        text = { Text("Открыть буфер / Заметки") },
                        onClick = { expandedMenu = null; onOpenInternalApp(InternalAppType.NOTES) }
                    )
                }
            }

            // View menu
            Box {
                Text(
                    text = "View",
                    color = colors.textPrimary.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { expandedMenu = if (expandedMenu == "VIEW") null else "VIEW" }
                )
                DropdownMenu(expanded = expandedMenu == "VIEW", onDismissRequest = { expandedMenu = null }) {
                    DropdownMenuItem(
                        text = { Text("Открыть Launchpad") },
                        onClick = { expandedMenu = null; onToggleLaunchpad() }
                    )
                    DropdownMenuItem(
                        text = { Text("Поиск Spotlight") },
                        onClick = { expandedMenu = null; onToggleSpotlight() }
                    )
                    DropdownMenuItem(
                        text = { Text("Переключить тему (Тёмная / Светлая)") },
                        onClick = { expandedMenu = null; onToggleTheme() }
                    )
                }
            }

            // Window menu
            Box {
                Text(
                    text = "Window",
                    color = colors.textPrimary.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { expandedMenu = if (expandedMenu == "WINDOW") null else "WINDOW" }
                )
                DropdownMenu(expanded = expandedMenu == "WINDOW", onDismissRequest = { expandedMenu = null }) {
                    DropdownMenuItem(
                        text = { Text("Свернуть активное окно") },
                        onClick = { expandedMenu = null; onMinimizeActiveWindow() }
                    )
                    DropdownMenuItem(
                        text = { Text("Развернуть / Восстановить") },
                        onClick = { expandedMenu = null; onMaximizeActiveWindow() }
                    )
                    DropdownMenuItem(
                        text = { Text("Закрыть окно") },
                        onClick = { expandedMenu = null; onCloseActiveWindow() }
                    )
                }
            }

            // Help menu
            Box {
                Text(
                    text = "Help",
                    color = colors.textPrimary.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    modifier = Modifier.clickable { expandedMenu = if (expandedMenu == "HELP") null else "HELP" }
                )
                DropdownMenu(expanded = expandedMenu == "HELP", onDismissRequest = { expandedMenu = null }) {
                    DropdownMenuItem(
                        text = { Text("Горячие клавиши и справка") },
                        onClick = { expandedMenu = null; onOpenInternalApp(InternalAppType.ABOUT_MAC) }
                    )
                }
            }
        }

        // Right side: Real Android system indicators
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (systemStatus.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = "Wi-Fi",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(15.dp)
                    .clickable { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_WIFI_SETTINGS) }
            )

            Icon(
                imageVector = if (systemStatus.isBluetoothEnabled) Icons.Rounded.Bluetooth else Icons.Rounded.BluetoothDisabled,
                contentDescription = "Bluetooth",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(15.dp)
                    .clickable { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
            )

            Icon(
                imageVector = if (systemStatus.volumePercent > 0) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                contentDescription = "Volume",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(15.dp)
                    .clickable { onToggleControlCenter() }
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onToggleControlCenter() }
            ) {
                Text(
                    text = "${systemStatus.batteryPercent}%",
                    color = colors.textPrimary,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = if (systemStatus.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = "Battery",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }

            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Spotlight",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(15.dp)
                    .clickable { onToggleSpotlight() }
            )

            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Control Center",
                tint = colors.textPrimary,
                modifier = Modifier
                    .size(15.dp)
                    .clickable { onToggleControlCenter() }
            )

            Text(
                text = clockText,
                color = colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable { AndroidSystemBridge.expandSystemNotificationShade(context) }
            )
        }
    }
}
