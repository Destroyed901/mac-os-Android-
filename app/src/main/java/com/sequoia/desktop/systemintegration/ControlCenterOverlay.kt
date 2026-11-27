package com.sequoia.desktop.systemintegration

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import com.sequoia.desktop.designsystem.SequoiaGlassPanel

@Composable
fun ControlCenterOverlay(
    status: RealSystemStatus,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSequoiaSettings: () -> Unit,
    onStatusRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalSequoiaColors.current
    var sliderVolume by remember(status.volumePercent) { mutableFloatStateOf(status.volumePercent / 100f) }

    SequoiaGlassPanel(
        modifier = modifier.width(320.dp),
        cornerRadius = 20.dp,
        elevated = true
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Пункт управления",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            // Connectivity tiles (open real Android settings because Android restricts silent toggling)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ControlTile(
                    title = "Wi-Fi",
                    subtitle = if (status.isWifiConnected) "Подключено" else "Открыть настройки",
                    icon = Icons.Rounded.Wifi,
                    active = status.isWifiConnected,
                    modifier = Modifier.weight(1f),
                    onClick = { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_WIFI_SETTINGS) }
                )
                ControlTile(
                    title = "Bluetooth",
                    subtitle = if (status.isBluetoothEnabled) "Вкл." else "Выкл. / Настр.",
                    icon = Icons.Rounded.Bluetooth,
                    active = status.isBluetoothEnabled,
                    modifier = Modifier.weight(1f),
                    onClick = { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ControlTile(
                    title = if (darkTheme) "Тёмная тема" else "Светлая тема",
                    subtitle = "macOS Sequoia",
                    icon = if (darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                    active = darkTheme,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleTheme
                )
                ControlTile(
                    title = "Уведомления",
                    subtitle = "Панель Android",
                    icon = Icons.Rounded.Notifications,
                    active = false,
                    modifier = Modifier.weight(1f),
                    onClick = { AndroidSystemBridge.expandSystemNotificationShade(context) }
                )
            }

            // Real Volume Slider via AudioManager
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.textPrimary.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Звук мультимедиа", color = colors.textPrimary, fontSize = 12.sp)
                    Text("${(sliderVolume * 100).toInt()}%", color = colors.textSecondary, fontSize = 12.sp)
                }
                Slider(
                    value = sliderVolume,
                    onValueChange = {
                        sliderVolume = it
                        AndroidSystemBridge.setMediaVolumePercent(context, (it * 100).toInt())
                        onStatusRefresh()
                    }
                )
            }

            // Brightness (opens Display Settings safely without WRITE_SETTINGS abuse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.textPrimary.copy(alpha = 0.08f))
                    .clickable { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_DISPLAY_SETTINGS) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Яркость экрана: ${status.brightnessPercent}%", color = colors.textPrimary, fontSize = 12.sp)
                }
                Text("Изменить →", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }

            // Battery & Quick Settings footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Батарея: ${status.batteryPercent}%${if (status.isCharging) " ⚡" else ""}",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                TextButton(onClick = onOpenSequoiaSettings) {
                    Text("Настройки Sequoia", color = colors.accent, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ControlTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalSequoiaColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) colors.accent.copy(alpha = 0.25f) else colors.textPrimary.copy(alpha = 0.08f))
            .clickable { onClick() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (active) colors.accent else colors.textPrimary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) Color.White else colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(title, color = colors.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(subtitle, color = colors.textSecondary, fontSize = 10.sp, maxLines = 1)
        }
    }
}
