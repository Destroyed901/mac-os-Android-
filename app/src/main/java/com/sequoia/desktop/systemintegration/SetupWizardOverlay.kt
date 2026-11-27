package com.sequoia.desktop.systemintegration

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sequoia.desktop.core.model.OrientationMode
import com.sequoia.desktop.core.model.SequoiaSettings
import com.sequoia.desktop.core.model.WallpaperPreset
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import com.sequoia.desktop.designsystem.SequoiaGlassPanel

@Composable
fun SetupWizardOverlay(
    settings: SequoiaSettings,
    isDefaultHome: Boolean,
    onRefreshHomeStatus: () -> Unit,
    onUpdateSettings: ((SequoiaSettings) -> SequoiaSettings) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalSequoiaColors.current
    var step by remember { mutableIntStateOf(1) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99080C14)),
        contentAlignment = Alignment.Center
    ) {
        SequoiaGlassPanel(
            modifier = Modifier
                .width(640.dp)
                .height(450.dp),
            cornerRadius = 24.dp,
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Step indicator header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Шаг $step из 7",
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..7).forEach { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == step) 18.dp else 7.dp, 7.dp)
                                    .clip(CircleShape)
                                    .background(if (idx <= step) colors.accent else colors.textSecondary.copy(alpha = 0.3f))
                            )
                        }
                    }
                }

                // Step body
                Column(
                    modifier = Modifier.weight(1f).padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    when (step) {
                        1 -> {
                            Icon(Icons.Rounded.LaptopMac, contentDescription = null, tint = colors.accent, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Добро пожаловать в Sequoia Desktop", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Альтернативный рабочий стол для Lenovo Tab M11 в стиле macOS Sequoia: верхняя строка меню, стеклянный Dock, Finder, Launchpad и оконная система.",
                                color = colors.textSecondary,
                                fontSize = 14.sp
                            )
                        }

                        2 -> {
                            Text("Выбор Sequoia Desktop как домашнего экрана", color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "Android требует явного подтверждения пользователя для смены приложения «Главный экран» (HOME Launcher). Нажмите кнопку ниже, чтобы открыть системный выбор.",
                                color = colors.textSecondary,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    AndroidSystemBridge.openHomeLauncherSettings(context)
                                    onRefreshHomeStatus()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                            ) {
                                Text("Сделать основным рабочим столом")
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isDefaultHome) "Статус: Sequoia Desktop уже выбран основным рабочим столом ✓"
                                else "Статус: сейчас выбран другой лаунчер (нажмите кнопку выше и выберите Sequoia Desktop)",
                                color = if (isDefaultHome) Color(0xFF28C840) else colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }

                        3 -> {
                            Text("Как это работает на Lenovo Tab M11", color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "1. В открывшемся окне Android выберите «Главный экран» → «Sequoia Desktop».
" +
                                    "2. После этого кнопка «Домой» и перезагрузка планшета будут сразу открывать Sequoia Desktop.
" +
                                    "3. Для максимального сходства с MacBook рекомендуем отключить стандартную «Панель задач» Lenovo в настройках планшета.",
                                color = colors.textSecondary,
                                fontSize = 14.sp,
                                lineHeight = 21.sp
                            )
                        }

                        4 -> {
                            Text("Настройка ориентации экрана", color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))
                            OrientationMode.entries.forEach { mode ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (settings.orientationMode == mode) colors.accent.copy(alpha = 0.25f) else colors.textPrimary.copy(alpha = 0.06f))
                                        .clickable { onUpdateSettings { it.copy(orientationMode = mode) } }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = settings.orientationMode == mode,
                                        onClick = { onUpdateSettings { it.copy(orientationMode = mode) } }
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(mode.label, color = colors.textPrimary, fontSize = 14.sp)
                                }
                            }
                        }

                        5 -> {
                            Text("Настройка Dock", color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Размер иконок Dock: ${settings.dockIconSizeDp.toInt()} dp", color = colors.textPrimary, fontSize = 13.sp)
                            Slider(
                                value = settings.dockIconSizeDp,
                                valueRange = 40f..68f,
                                onValueChange = { v -> onUpdateSettings { it.copy(dockIconSizeDp = v) } }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Автоматически скрывать Dock", color = colors.textPrimary, fontSize = 14.sp)
                                Switch(
                                    checked = settings.dockAutoHide,
                                    onCheckedChange = { checked -> onUpdateSettings { it.copy(dockAutoHide = checked) } }
                                )
                            }
                        }

                        6 -> {
                            Text("Выбор обоев macOS Sequoia", color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            WallpaperPreset.entries.forEach { preset ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (settings.wallpaper == preset) colors.accent.copy(alpha = 0.25f) else colors.textPrimary.copy(alpha = 0.06f))
                                        .clickable { onUpdateSettings { it.copy(wallpaper = preset) } }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(preset.title, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                        Text(preset.subtitle, color = colors.textSecondary, fontSize = 11.sp)
                                    }
                                    if (settings.wallpaper == preset) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.accent)
                                    }
                                }
                            }
                        }

                        7 -> {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF28C840), modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Настройка завершена", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Все параметры сохранены локально. Вы всегда можете изменить настройки Dock, обои, горячие клавиши и повторно открыть этот мастер в разделе System Settings → General.",
                                color = colors.textSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Bottom navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (step > 1) {
                        OutlinedButton(onClick = { step-- }) {
                            Text("Назад")
                        }
                    } else {
                        TextButton(onClick = onFinish) {
                            Text("Пропустить", color = colors.textSecondary)
                        }
                    }

                    Button(
                        onClick = {
                            if (step < 7) step++ else onFinish()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                    ) {
                        Text(if (step < 7) "Далее" else "Начать работу")
                    }
                }
            }
        }
    }
}
