package com.sequoia.desktop.windowmanager

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sequoia.desktop.core.model.*
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import com.sequoia.desktop.designsystem.SequoiaColors
import com.sequoia.desktop.designsystem.SequoiaGlassPanel
import com.sequoia.desktop.finder.FinderWindowContent
import com.sequoia.desktop.settings.SystemSettingsWindowContent
import kotlin.math.roundToInt

@Composable
fun SequoiaWindowLayer(
    windows: List<DesktopWindowState>,
    activeWindowId: String?,
    settings: SequoiaSettings,
    isDefaultHome: Boolean,
    safTreeUri: String?,
    notesContent: String,
    reminders: List<Pair<String, Boolean>>,
    trashItems: List<DesktopItem>,
    installedAppsCount: Int,
    onFocusWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onMinimizeWindow: (String) -> Unit,
    onToggleMaximizeWindow: (String) -> Unit,
    onMoveWindow: (String, Float, Float) -> Unit,
    onResizeWindow: (String, Float, Float) -> Unit,
    onUpdateSettings: ((SequoiaSettings) -> SequoiaSettings) -> Unit,
    onReopenWizard: () -> Unit,
    onRefreshHomeStatus: () -> Unit,
    onSaveSafTreeUri: (String?) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onAddReminder: (String) -> Unit,
    onToggleReminder: (Int) -> Unit,
    onRestoreTrashItem: (String) -> Unit,
    onEmptyTrashConfirmed: () -> Unit
) {
    val density = LocalDensity.current
    val visibleWindows = remember(windows) {
        windows.filterNot { it.isMinimized }.sortedBy { it.zIndex }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        visibleWindows.forEach { win ->
            val isActive = win.id == activeWindowId
            val xPx = with(density) { win.xDp.dp.toPx() }.roundToInt()
            val yPx = with(density) { win.yDp.dp.toPx() }.roundToInt()

            val windowModifier = if (win.isMaximized) {
                Modifier
                    .fillMaxSize()
                    .padding(top = 30.dp, bottom = 88.dp)
                    .zIndex(win.zIndex.toFloat())
            } else {
                Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .width(win.widthDp.dp)
                    .height(win.heightDp.dp)
                    .zIndex(win.zIndex.toFloat())
            }

            SequoiaGlassPanel(
                modifier = windowModifier.clickable { onFocusWindow(win.id) },
                cornerRadius = 14.dp,
                elevated = isActive,
                shadowElevation = if (isActive) 22.dp else 10.dp
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // macOS Window Titlebar with Traffic Lights
                    WindowTitleBar(
                        title = win.title,
                        isActive = isActive,
                        onClose = { onCloseWindow(win.id) },
                        onMinimize = { onMinimizeWindow(win.id) },
                        onMaximize = { onToggleMaximizeWindow(win.id) },
                        onDrag = { dxPx, dyPx ->
                            val dxDp = with(density) { dxPx.toDp().value }
                            val dyDp = with(density) { dyPx.toDp().value }
                            onFocusWindow(win.id)
                            onMoveWindow(win.id, dxDp, dyDp)
                        }
                    )

                    // Window Body
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (win.appType) {
                            InternalAppType.FINDER -> {
                                FinderWindowContent(
                                    safTreeUriString = safTreeUri,
                                    onSaveSafTreeUri = onSaveSafTreeUri
                                )
                            }

                            InternalAppType.SETTINGS -> {
                                SystemSettingsWindowContent(
                                    settings = settings,
                                    isDefaultHome = isDefaultHome,
                                    installedAppsCount = installedAppsCount,
                                    onUpdateSettings = onUpdateSettings,
                                    onReopenWizard = onReopenWizard,
                                    onRefreshHomeStatus = onRefreshHomeStatus
                                )
                            }

                            InternalAppType.NOTES -> {
                                NotesWindowContent(
                                    text = notesContent,
                                    onTextChange = onUpdateNotes
                                )
                            }

                            InternalAppType.REMINDERS -> {
                                RemindersWindowContent(
                                    reminders = reminders,
                                    onAdd = onAddReminder,
                                    onToggle = onToggleReminder
                                )
                            }

                            InternalAppType.ABOUT_MAC -> {
                                AboutMacWindowContent()
                            }

                            InternalAppType.TRASH -> {
                                TrashWindowContent(
                                    items = trashItems,
                                    onRestore = onRestoreTrashItem,
                                    onEmptyConfirmed = onEmptyTrashConfirmed
                                )
                            }

                            InternalAppType.TEXT_VIEWER -> {
                                TextField(
                                    value = win.payloadText,
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        // Bottom-right Resize Handle
                        if (!win.isMaximized) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(20.dp)
                                    .pointerInput(win.id) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val dwDp = with(density) { dragAmount.x.toDp().value }
                                            val dhDp = with(density) { dragAmount.y.toDp().value }
                                            onResizeWindow(win.id, dwDp, dhDp)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = "Resize",
                                    tint = LocalSequoiaColors.current.textSecondary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowTitleBar(
    title: String,
    isActive: Boolean,
    onClose: () -> Unit,
    onMinimize: () -> Unit,
    onMaximize: () -> Unit,
    onDrag: (Float, Float) -> Unit
) {
    val colors = LocalSequoiaColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .background(colors.textPrimary.copy(alpha = if (isActive) 0.06f else 0.02f))
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // macOS Traffic Lights
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(SequoiaColors.TrafficRed)
                    .clickable { onClose() }
            )
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(SequoiaColors.TrafficYellow)
                    .clickable { onMinimize() }
            )
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(SequoiaColors.TrafficGreen)
                    .clickable { onMaximize() }
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun NotesWindowContent(
    text: String,
    onTextChange: (String) -> Unit
) {
    val colors = LocalSequoiaColors.current
    TextField(
        value = text,
        onValueChange = onTextChange,
        modifier = Modifier.fillMaxSize(),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary
        )
    )
}

@Composable
private fun RemindersWindowContent(
    reminders: List<Pair<String, Boolean>>,
    onAdd: (String) -> Unit,
    onToggle: (Int) -> Unit
) {
    val colors = LocalSequoiaColors.current
    var draft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Новое напоминание...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { onAdd(draft); draft = "" },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) {
                Text("Добавить")
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(reminders) { idx, (label, done) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.textPrimary.copy(alpha = 0.05f))
                        .clickable { onToggle(idx) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = done, onCheckedChange = { onToggle(idx) })
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(label, color = if (done) colors.textSecondary else colors.textPrimary, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun TrashWindowContent(
    items: List<DesktopItem>,
    onRestore: (String) -> Unit,
    onEmptyConfirmed: () -> Unit
) {
    val colors = LocalSequoiaColors.current
    var showConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Удалённые ярлыки рабочего стола (${items.size})", color = colors.textSecondary, fontSize = 12.sp)
            if (items.isNotEmpty()) {
                OutlinedButton(onClick = { showConfirm = true }) {
                    Text("Очистить корзину", fontSize = 12.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Корзина пуста", color = colors.textSecondary, fontSize = 14.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(items, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.textPrimary.copy(alpha = 0.05f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.title, color = colors.textPrimary, fontSize = 13.sp)
                        TextButton(onClick = { onRestore(item.id) }) {
                            Text("Восстановить", color = colors.accent, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text("Очистить корзину?") },
            text = { Text("Все ярлыки в корзине будут окончательно удалены (сами Android-приложения останутся установленными).") },
            confirmButton = {
                TextButton(onClick = { showConfirm = false; onEmptyConfirmed() }) {
                    Text("Очистить", color = SequoiaColors.TrafficRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun AboutMacWindowContent() {
    val colors = LocalSequoiaColors.current
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.LaptopMac, contentDescription = null, tint = colors.accent, modifier = Modifier.size(64.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text("Sequoia Desktop", color = colors.textPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("macOS Sequoia-inspired Android HOME Launcher", color = colors.textSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(14.dp))
        Text("Целевое устройство: Lenovo Tab M11 (1920×1200, ARM64)", color = colors.textPrimary, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            "Горячие клавиши: Alt+Tab (переключение окон), Escape (закрыть меню/Launchpad/Spotlight), ПКМ / долгое нажатие (контекстное меню).",
            color = colors.textSecondary,
            fontSize = 11.sp
        )
    }
}
