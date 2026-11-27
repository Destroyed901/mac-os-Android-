package com.sequoia.desktop.desktop

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sequoia.desktop.core.model.*
import com.sequoia.desktop.core.viewmodel.SequoiaViewModel
import com.sequoia.desktop.designsystem.LocalSequoiaColors
import com.sequoia.desktop.designsystem.SequoiaGlassPanel
import com.sequoia.desktop.designsystem.SequoiaWallpaperCanvas
import com.sequoia.desktop.dock.SequoiaDock
import com.sequoia.desktop.launchpad.LaunchpadOverlay
import com.sequoia.desktop.launchpad.SpotlightOverlay
import com.sequoia.desktop.menubar.SequoiaMenuBar
import com.sequoia.desktop.systemintegration.AndroidSystemBridge
import com.sequoia.desktop.systemintegration.ControlCenterOverlay
import com.sequoia.desktop.systemintegration.SetupWizardOverlay
import com.sequoia.desktop.windowmanager.SequoiaWindowLayer
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun SequoiaShellScreen(
    viewModel: SequoiaViewModel,
    onRefreshSystemBars: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalSequoiaColors.current
    val uiState by viewModel.uiState.collectAsState()

    var systemStatus by remember { mutableStateOf(AndroidSystemBridge.getRealSystemStatus(context)) }
    var desktopContextMenuOpen by remember { mutableStateOf(false) }
    var renameItemTarget by remember { mutableStateOf<DesktopItem?>(null) }
    var openedFolderTarget by remember { mutableStateOf<DesktopItem?>(null) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        while (true) {
            systemStatus = AndroidSystemBridge.getRealSystemStatus(context)
            delay(8000)
        }
    }

    // Never trap system Home button; Back button dismisses open overlays cleanly
    BackHandler(
        enabled = uiState.isLaunchpadOpen || uiState.isSpotlightOpen || uiState.isControlCenterOpen || uiState.isWindowSwitcherOpen
    ) {
        viewModel.closeAllOverlays()
    }

    val activeWindowTitle = remember(uiState.windows, uiState.activeWindowId) {
        uiState.windows.find { it.id == uiState.activeWindowId }?.title ?: "Sequoia Desktop"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        event.key == Key.Escape -> {
                            viewModel.closeAllOverlays()
                            desktopContextMenuOpen = false
                            openedFolderTarget = null
                            true
                        }
                        event.key == Key.Tab && event.isAltPressed -> {
                            viewModel.cycleWindowsAltTab()
                            true
                        }
                        event.key == Key.Spacebar && (event.isCtrlPressed || event.isMetaPressed) -> {
                            viewModel.setSpotlightOpen(!uiState.isSpotlightOpen)
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .onPointerEvent(PointerEventType.Press) { pointerEvent ->
                if (pointerEvent.button == PointerButton.Secondary) {
                    desktopContextMenuOpen = true
                }
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    viewModel.closeAllOverlays()
                    desktopContextMenuOpen = false
                },
                onLongClick = {
                    desktopContextMenuOpen = true
                }
            )
    ) {
        // 1. macOS Sequoia Wallpaper
        SequoiaWallpaperCanvas(preset = uiState.settings.wallpaper)

        // 2. Desktop Widgets (Clock + Calendar)
        DesktopWidgetsRow(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 42.dp, start = 24.dp)
        )

        // 3. Draggable Desktop Icons & Folders
        if (uiState.settings.showDesktopIcons) {
            DesktopCanvasItems(
                items = uiState.desktopItems,
                installedApps = uiState.installedApps,
                iconSizeDp = uiState.settings.desktopIconSizeDp,
                onMoveItem = { id, x, y -> viewModel.moveDesktopItem(id, x, y) },
                onOpenItem = { item ->
                    if (item.type == DesktopItemType.FOLDER) {
                        openedFolderTarget = item
                    } else {
                        item.packageName?.let { pkg ->
                            AndroidSystemBridge.launchApp(
                                context,
                                pkg,
                                splitScreen = uiState.settings.enableSplitScreenLaunch
                            )
                        }
                    }
                },
                onRenameItem = { renameItemTarget = it },
                onDeleteToTrash = { viewModel.moveDesktopItemToTrash(it.id) }
            )
        }

        // Desktop Right-Click / Long-Press Context Menu
        if (desktopContextMenuOpen) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
            ) {
                DropdownMenu(
                    expanded = desktopContextMenuOpen,
                    onDismissRequest = { desktopContextMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Новая папка") },
                        onClick = {
                            desktopContextMenuOpen = false
                            viewModel.createDesktopFolder()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Упорядочить значки") },
                        onClick = {
                            desktopContextMenuOpen = false
                            viewModel.arrangeDesktopIcons()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Сменить обои") },
                        onClick = {
                            desktopContextMenuOpen = false
                            val presets = WallpaperPreset.entries
                            val next = presets[(presets.indexOf(uiState.settings.wallpaper) + 1) % presets.size]
                            viewModel.updateSettings { it.copy(wallpaper = next) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Настройки рабочего стола...") },
                        onClick = {
                            desktopContextMenuOpen = false
                            viewModel.openInternalWindow(InternalAppType.SETTINGS)
                        }
                    )
                }
            }
        }

        // 4. Internal Multi-Window System
        SequoiaWindowLayer(
            windows = uiState.windows,
            activeWindowId = uiState.activeWindowId,
            settings = uiState.settings,
            isDefaultHome = uiState.isDefaultHomeLauncher,
            safTreeUri = uiState.safTreeUri,
            notesContent = uiState.notesContent,
            reminders = uiState.reminders,
            trashItems = uiState.trashItems,
            installedAppsCount = uiState.installedApps.size,
            onFocusWindow = viewModel::focusWindow,
            onCloseWindow = viewModel::closeWindow,
            onMinimizeWindow = viewModel::minimizeWindow,
            onToggleMaximizeWindow = viewModel::toggleMaximizeWindow,
            onMoveWindow = viewModel::moveWindow,
            onResizeWindow = viewModel::resizeWindow,
            onUpdateSettings = viewModel::updateSettings,
            onReopenWizard = viewModel::reopenSetupWizard,
            onRefreshHomeStatus = {
                viewModel.refreshAppsAndHomeStatus()
                onRefreshSystemBars()
            },
            onSaveSafTreeUri = viewModel::setSafTreeUri,
            onUpdateNotes = viewModel::updateNotes,
            onAddReminder = viewModel::addReminder,
            onToggleReminder = viewModel::toggleReminder,
            onRestoreTrashItem = viewModel::restoreFromTrash,
            onEmptyTrashConfirmed = viewModel::emptyTrashConfirmed
        )

        // 5. Top Menu Bar
        if (uiState.settings.showMenuBar) {
            SequoiaMenuBar(
                activeWindowTitle = activeWindowTitle,
                systemStatus = systemStatus,
                onOpenInternalApp = { viewModel.openInternalWindow(it) },
                onCreateNewFolder = { viewModel.createDesktopFolder() },
                onArrangeDesktopIcons = { viewModel.arrangeDesktopIcons() },
                onToggleLaunchpad = { viewModel.setLaunchpadOpen(!uiState.isLaunchpadOpen) },
                onToggleSpotlight = { viewModel.setSpotlightOpen(!uiState.isSpotlightOpen) },
                onToggleControlCenter = { viewModel.setControlCenterOpen(!uiState.isControlCenterOpen) },
                onToggleTheme = { viewModel.updateSettings { it.copy(darkTheme = !it.darkTheme) } },
                onMinimizeActiveWindow = { uiState.activeWindowId?.let(viewModel::minimizeWindow) },
                onMaximizeActiveWindow = { uiState.activeWindowId?.let(viewModel::toggleMaximizeWindow) },
                onCloseActiveWindow = { uiState.activeWindowId?.let(viewModel::closeWindow) }
            )
        }

        // 6. Control Center Popover
        if (uiState.isControlCenterOpen) {
            ControlCenterOverlay(
                status = systemStatus,
                darkTheme = uiState.settings.darkTheme,
                onToggleTheme = { viewModel.updateSettings { it.copy(darkTheme = !it.darkTheme) } },
                onOpenSequoiaSettings = { viewModel.openInternalWindow(InternalAppType.SETTINGS) },
                onStatusRefresh = { systemStatus = AndroidSystemBridge.getRealSystemStatus(context) },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 36.dp, end = 14.dp)
            )
        }

        // 7. Bottom / Side Dock
        val dockAlignment = when (uiState.settings.dockPosition) {
            DockPosition.BOTTOM -> Alignment.BottomCenter
            DockPosition.LEFT -> Alignment.CenterStart
            DockPosition.RIGHT -> Alignment.CenterEnd
        }

        SequoiaDock(
            settings = uiState.settings,
            installedApps = uiState.installedApps,
            pinnedPackages = uiState.pinnedDockPackages,
            openWindows = uiState.windows,
            trashCount = uiState.trashItems.size,
            onOpenInternalApp = { viewModel.openInternalWindow(it) },
            onToggleLaunchpad = { viewModel.setLaunchpadOpen(!uiState.isLaunchpadOpen) },
            onLaunchAndroidApp = { label, pkgs -> viewModel.launchAndroidAppOrPrompt(label, pkgs) },
            onUnpinPackage = { viewModel.togglePinToDock(it) },
            modifier = Modifier
                .align(dockAlignment)
                .padding(10.dp)
        )

        // 8. Launchpad Overlay
        AnimatedVisibility(
            visible = uiState.isLaunchpadOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            LaunchpadOverlay(
                apps = uiState.installedApps,
                customOrder = uiState.launchpadOrder,
                pinnedPackages = uiState.pinnedDockPackages,
                onDismiss = { viewModel.setLaunchpadOpen(false) },
                onLaunchApp = { app ->
                    viewModel.setLaunchpadOpen(false)
                    AndroidSystemBridge.launchApp(
                        context,
                        app.packageName,
                        splitScreen = uiState.settings.enableSplitScreenLaunch
                    )
                },
                onTogglePinDock = viewModel::togglePinToDock,
                onAddToDesktop = viewModel::addAppToDesktop,
                onSwapOrder = viewModel::swapLaunchpadApps
            )
        }

        // 9. Spotlight Search Overlay
        AnimatedVisibility(
            visible = uiState.isSpotlightOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SpotlightOverlay(
                apps = uiState.installedApps,
                onDismiss = { viewModel.setSpotlightOpen(false) },
                onLaunchApp = { app ->
                    viewModel.setSpotlightOpen(false)
                    AndroidSystemBridge.launchApp(
                        context,
                        app.packageName,
                        splitScreen = uiState.settings.enableSplitScreenLaunch
                    )
                }
            )
        }

        // 10. Alt+Tab Window Switcher HUD
        if (uiState.isWindowSwitcherOpen && uiState.windows.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable { viewModel.dismissWindowSwitcher() },
                contentAlignment = Alignment.Center
            ) {
                SequoiaGlassPanel(cornerRadius = 18.dp, elevated = true) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        uiState.windows.forEach { win ->
                            val selected = win.id == uiState.activeWindowId
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) colors.accent.copy(alpha = 0.3f) else Color.Transparent)
                                    .clickable {
                                        viewModel.focusWindow(win.id)
                                        viewModel.dismissWindowSwitcher()
                                    }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.WebAsset, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(win.title, color = colors.textPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // 11. First-run 7-step Setup Wizard
        if (!uiState.settings.onboardingCompleted) {
            SetupWizardOverlay(
                settings = uiState.settings,
                isDefaultHome = uiState.isDefaultHomeLauncher,
                onRefreshHomeStatus = { viewModel.refreshAppsAndHomeStatus() },
                onUpdateSettings = viewModel::updateSettings,
                onFinish = {
                    viewModel.completeOnboarding()
                    viewModel.refreshAppsAndHomeStatus()
                }
            )
        }
    }

    // Missing Android App Install Dialog (no fake apps)
    uiState.missingAppPrompt?.let { (label, packages) ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissMissingAppPrompt() },
            title = { Text("Приложение «$label» не установлено") },
            text = { Text("На планшете не найдено подходящее Android-приложение. Открыть Google Play для установки?") },
            confirmButton = {
                TextButton(onClick = {
                    val pkg = packages.firstOrNull()
                    viewModel.dismissMissingAppPrompt()
                    if (pkg != null) AndroidSystemBridge.openPlayStoreForPackage(context, pkg)
                }) {
                    Text("Установить из Play Store")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissMissingAppPrompt() }) {
                    Text("Закрыть")
                }
            }
        )
    }

    // Rename Desktop Shortcut / Folder Dialog
    renameItemTarget?.let { target ->
        var text by remember { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameItemTarget = null },
            title = { Text("Переименовать ярлык") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameDesktopItem(target.id, text)
                    renameItemTarget = null
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { renameItemTarget = null }) { Text("Отмена") }
            }
        )
    }

    // Folder Popup Dialog
    openedFolderTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { openedFolderTarget = null },
            title = { Text(folder.title) },
            text = {
                val folderApps = uiState.installedApps.filter { folder.folderItems.contains(it.packageName) }
                if (folderApps.isEmpty()) {
                    Text("Папка пуста. Закрепляйте приложения через Launchpad.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        folderApps.forEach { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        openedFolderTarget = null
                                        AndroidSystemBridge.launchApp(context, app.packageName)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(app.name, fontSize = 14.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { openedFolderTarget = null }) { Text("Закрыть") }
            }
        )
    }
}

@Composable
private fun DesktopWidgetsRow(modifier: Modifier = Modifier) {
    val colors = LocalSequoiaColors.current
    var timeStr by remember { mutableStateOf("") }
    var dateStr by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEEE, d MMMM", Locale("ru"))
        while (true) {
            val now = Date()
            timeStr = timeFmt.format(now)
            dateStr = dateFmt.format(now).replaceFirstChar { it.uppercase() }
            delay(5000)
        }
    }

    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SequoiaGlassPanel(cornerRadius = 18.dp, modifier = Modifier.width(150.dp).height(104.dp)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ЧАСЫ", color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(timeStr, color = colors.textPrimary, fontSize = 28.sp, fontWeight = FontWeight.Light)
                Text("Lenovo Tab M11", color = colors.textSecondary, fontSize = 11.sp)
            }
        }

        SequoiaGlassPanel(cornerRadius = 18.dp, modifier = Modifier.width(175.dp).height(104.dp)) {
            Column(
                modifier = Modifier.fillMaxSize().padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("КАЛЕНДАРЬ", color = Color(0xFFFF5F57), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Text(dateStr, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                Text("Sequoia Desktop", color = colors.textSecondary, fontSize = 11.sp)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
private fun DesktopCanvasItems(
    items: List<DesktopItem>,
    installedApps: List<InstalledAppInfo>,
    iconSizeDp: Float,
    onMoveItem: (String, Float, Float) -> Unit,
    onOpenItem: (DesktopItem) -> Unit,
    onRenameItem: (DesktopItem) -> Unit,
    onDeleteToTrash: (DesktopItem) -> Unit
) {
    val colors = LocalSequoiaColors.current
    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize()) {
        items.forEach { item ->
            var curX by remember(item.id, item.xDp) { mutableFloatStateOf(item.xDp) }
            var curY by remember(item.id, item.yDp) { mutableFloatStateOf(item.yDp) }
            var contextOpen by remember { mutableStateOf(false) }

            val xPx = with(density) { curX.dp.toPx() }.roundToInt()
            val yPx = with(density) { curY.dp.toPx() }.roundToInt()

            val appInfo = remember(item.packageName, installedApps) {
                item.packageName?.let { pkg -> installedApps.find { it.packageName == pkg } }
            }

            Column(
                modifier = Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .width((iconSizeDp + 34f).dp)
                    .pointerInput(item.id) {
                        detectDragGestures(
                            onDragEnd = { onMoveItem(item.id, curX, curY) }
                        ) { change, dragAmount ->
                            change.consume()
                            curX += with(density) { dragAmount.x.toDp().value }
                            curY += with(density) { dragAmount.y.toDp().value }
                        }
                    }
                    .onPointerEvent(PointerEventType.Press) { event ->
                        if (event.button == PointerButton.Secondary) {
                            contextOpen = true
                        }
                    }
                    .combinedClickable(
                        onClick = { onOpenItem(item) },
                        onLongClick = { contextOpen = true }
                    )
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (item.type == DesktopItemType.FOLDER) {
                    Box(
                        modifier = Modifier
                            .size(iconSizeDp.dp)
                            .shadow(6.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.glassSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = item.title,
                            tint = colors.accent,
                            modifier = Modifier.size((iconSizeDp * 0.62f).dp)
                        )
                    }
                } else if (appInfo?.icon != null) {
                    Image(
                        bitmap = appInfo.icon,
                        contentDescription = item.title,
                        modifier = Modifier
                            .size(iconSizeDp.dp)
                            .shadow(6.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(iconSizeDp.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Android,
                            contentDescription = item.title,
                            tint = colors.accent,
                            modifier = Modifier.size((iconSizeDp * 0.56f).dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                DropdownMenu(expanded = contextOpen, onDismissRequest = { contextOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Открыть") },
                        onClick = { contextOpen = false; onOpenItem(item) }
                    )
                    DropdownMenuItem(
                        text = { Text("Переименовать") },
                        onClick = { contextOpen = false; onRenameItem(item) }
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить в корзину") },
                        onClick = { contextOpen = false; onDeleteToTrash(item) }
                    )
                }
            }
        }
    }
}
