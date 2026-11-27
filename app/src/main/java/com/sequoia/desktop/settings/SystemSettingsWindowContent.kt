package com.sequoia.desktop.settings

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.sequoia.desktop.core.model.*
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import com.sequoia.desktop.systemintegration.AndroidSystemBridge

enum class SettingsSection(val title: String, val icon: ImageVector) {
    GENERAL("General", Icons.Rounded.Tune),
    APPEARANCE("Appearance", Icons.Rounded.Palette),
    DESKTOP("Desktop", Icons.Rounded.DesktopWindows),
    DOCK("Dock", Icons.Rounded.Dock),
    WALLPAPER("Wallpaper", Icons.Rounded.Wallpaper),
    DISPLAY("Display", Icons.Rounded.Monitor),
    KEYBOARD("Keyboard", Icons.Rounded.Keyboard),
    MOUSE("Mouse", Icons.Rounded.Mouse),
    SOUND("Sound", Icons.Rounded.VolumeUp),
    FILES("Files", Icons.Rounded.Folder),
    APPLICATIONS("Applications", Icons.Rounded.Apps),
    ABOUT("About", Icons.Rounded.Info)
}

@Composable
fun SystemSettingsWindowContent(
    settings: SequoiaSettings,
    isDefaultHome: Boolean,
    installedAppsCount: Int,
    onUpdateSettings: ((SequoiaSettings) -> SequoiaSettings) -> Unit,
    onReopenWizard: () -> Unit,
    onRefreshHomeStatus: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalSequoiaColors.current
    var selectedSection by remember { mutableStateOf(SettingsSection.GENERAL) }

    Row(modifier = Modifier.fillMaxSize()) {
        // Sidebar with all 12 sections
        LazyColumn(
            modifier = Modifier
                .width(190.dp)
                .fillMaxHeight()
                .background(colors.textPrimary.copy(alpha = 0.04f))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(SettingsSection.entries) { section ->
                val active = section == selectedSection
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) colors.accent.copy(alpha = 0.25f) else Color.Transparent)
                        .clickable { selectedSection = section }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = section.icon,
                        contentDescription = section.title,
                        tint = if (active) colors.accent else colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = section.title,
                        color = if (active) colors.textPrimary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        // Settings Detail Pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(selectedSection.title, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            HorizontalDivider(color = colors.glassBorder)

            when (selectedSection) {
                SettingsSection.GENERAL -> {
                    Text(
                        text = if (isDefaultHome) "Sequoia Desktop назначен приложением «Главный экран» по умолчанию ✓"
                        else "Sequoia Desktop ещё не выбран как основной HOME Launcher",
                        color = if (isDefaultHome) Color(0xFF28C840) else colors.textSecondary,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                AndroidSystemBridge.openHomeLauncherSettings(context)
                                onRefreshHomeStatus()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                        ) {
                            Text("Сделать основным рабочим столом")
                        }
                        OutlinedButton(onClick = onReopenWizard) {
                            Text("Открыть мастер настройки")
                        }
                    }
                    SettingsSwitchRow(
                        title = "Открывать Android-приложения в режиме Split-Screen (если поддерживается)",
                        checked = settings.enableSplitScreenLaunch,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(enableSplitScreenLaunch = c) } }
                    )
                }

                SettingsSection.APPEARANCE -> {
                    SettingsSwitchRow(
                        title = "Тёмная тема macOS Sequoia",
                        checked = settings.darkTheme,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(darkTheme = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Плавные анимации интерфейса",
                        checked = settings.animationsEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(animationsEnabled = c) } }
                    )
                }

                SettingsSection.DESKTOP -> {
                    SettingsSwitchRow(
                        title = "Показывать верхнюю строку меню (Menu Bar)",
                        checked = settings.showMenuBar,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showMenuBar = c) } }
                    )
                    SettingsSwitchRow(
                        title = "Показывать ярлыки и папки на рабочем столе",
                        checked = settings.showDesktopIcons,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(showDesktopIcons = c) } }
                    )
                    Text("Размер иконок рабочего стола: ${settings.desktopIconSizeDp.toInt()} dp", color = colors.textPrimary, fontSize = 13.sp)
                    Slider(
                        value = settings.desktopIconSizeDp,
                        valueRange = 42f..76f,
                        onValueChange = { v -> onUpdateSettings { it.copy(desktopIconSizeDp = v) } }
                    )
                }

                SettingsSection.DOCK -> {
                    Text("Размер иконок Dock: ${settings.dockIconSizeDp.toInt()} dp", color = colors.textPrimary, fontSize = 13.sp)
                    Slider(
                        value = settings.dockIconSizeDp,
                        valueRange = 40f..70f,
                        onValueChange = { v -> onUpdateSettings { it.copy(dockIconSizeDp = v) } }
                    )
                    Text("Прозрачность стекла Dock: ${(settings.dockOpacity * 100).toInt()}%", color = colors.textPrimary, fontSize = 13.sp)
                    Slider(
                        value = settings.dockOpacity,
                        valueRange = 0.3f..0.95f,
                        onValueChange = { v -> onUpdateSettings { it.copy(dockOpacity = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Автоматически скрывать Dock",
                        checked = settings.dockAutoHide,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(dockAutoHide = c) } }
                    )
                    Text("Положение Dock:", color = colors.textPrimary, fontSize = 13.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DockPosition.entries.forEach { pos ->
                            FilterChip(
                                selected = settings.dockPosition == pos,
                                onClick = { onUpdateSettings { it.copy(dockPosition = pos) } },
                                label = { Text(pos.label) }
                            )
                        }
                    }
                }

                SettingsSection.WALLPAPER -> {
                    WallpaperPreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (settings.wallpaper == preset) colors.accent.copy(alpha = 0.25f) else colors.textPrimary.copy(alpha = 0.05f))
                                .clickable { onUpdateSettings { it.copy(wallpaper = preset) } }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(preset.title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(preset.subtitle, color = colors.textSecondary, fontSize = 11.sp)
                            }
                            if (settings.wallpaper == preset) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.accent)
                            }
                        }
                    }
                }

                SettingsSection.DISPLAY -> {
                    Text("Масштаб интерфейса: ${String.format("%.2f", settings.uiScale)}x", color = colors.textPrimary, fontSize = 13.sp)
                    Slider(
                        value = settings.uiScale,
                        valueRange = 0.85f..1.25f,
                        onValueChange = { v -> onUpdateSettings { it.copy(uiScale = v) } }
                    )
                    SettingsSwitchRow(
                        title = "Immersive Mode (скрывать системные панели Android внутри оболочки)",
                        checked = settings.immersiveMode,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(immersiveMode = c) } }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OrientationMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.orientationMode == mode,
                                onClick = { onUpdateSettings { it.copy(orientationMode = mode) } },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                }

                SettingsSection.KEYBOARD -> {
                    Text("Поддерживаемые комбинации клавиш:", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("• Alt + Tab — переключение между внутренними окнами
• Escape — закрытие меню, Spotlight и Launchpad
• Ctrl + C / Ctrl + V / Ctrl + A / Ctrl + Z — работа с текстом и файлами
• Enter — подтверждение и запуск", color = colors.textSecondary, fontSize = 12.sp, lineHeight = 20.sp)
                    OutlinedButton(onClick = { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_HARD_KEYBOARD_SETTINGS) }) {
                        Text("Системные настройки клавиатуры Android")
                    }
                }

                SettingsSection.MOUSE -> {
                    SettingsSwitchRow(
                        title = "Естественная прокрутка (Natural Scrolling)",
                        checked = settings.naturalScrolling,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(naturalScrolling = c) } }
                    )
                    Text("Множитель чувствительности: ${String.format("%.1f", settings.pointerSpeedMultiplier)}x", color = colors.textPrimary, fontSize = 13.sp)
                    Slider(
                        value = settings.pointerSpeedMultiplier,
                        valueRange = 0.5f..2.0f,
                        onValueChange = { v -> onUpdateSettings { it.copy(pointerSpeedMultiplier = v) } }
                    )
                    OutlinedButton(onClick = { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_BLUETOOTH_SETTINGS) }) {
                        Text("Подключить Bluetooth-мышь")
                    }
                }

                SettingsSection.SOUND -> {
                    Text("Управление громкостью доступно в Пункте управления и в системных настройках Android.", color = colors.textSecondary, fontSize = 13.sp)
                    OutlinedButton(onClick = { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_SOUND_SETTINGS) }) {
                        Text("Открыть настройки звука Android")
                    }
                }

                SettingsSection.FILES -> {
                    Text("Finder использует Android Storage Access Framework (SAF) и MediaStore без запроса избыточных разрешений.", color = colors.textSecondary, fontSize = 13.sp)
                }

                SettingsSection.APPLICATIONS -> {
                    Text("Обнаружено установленных приложений Android: $installedAppsCount", color = colors.textPrimary, fontSize = 13.sp)
                    OutlinedButton(onClick = { AndroidSystemBridge.openAndroidSettings(context, Settings.ACTION_APPLICATION_SETTINGS) }) {
                        Text("Управление приложениями Android")
                    }
                }

                SettingsSection.ABOUT -> {
                    Text("Sequoia Desktop v1.0.0 (com.sequoia.desktop)", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Оптимизировано для Lenovo Tab M11 (1920×1200, ARM64).", color = colors.textSecondary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalSequoiaColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = colors.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f).padding(end = 12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
