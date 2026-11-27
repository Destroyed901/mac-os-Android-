package com.sequoia.desktop.core.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sequoia.desktop.core.data.PreferencesRepository
import com.sequoia.desktop.core.model.*
import com.sequoia.desktop.systemintegration.AndroidSystemBridge
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class SequoiaUiState(
    val settings: SequoiaSettings = SequoiaSettings(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val isDefaultHomeLauncher: Boolean = false,
    val desktopItems: List<DesktopItem> = emptyList(),
    val trashItems: List<DesktopItem> = emptyList(),
    val pinnedDockPackages: List<String> = emptyList(),
    val launchpadOrder: List<String> = emptyList(),
    val windows: List<DesktopWindowState> = emptyList(),
    val activeWindowId: String? = null,
    val isLaunchpadOpen: Boolean = false,
    val isSpotlightOpen: Boolean = false,
    val isControlCenterOpen: Boolean = false,
    val isWindowSwitcherOpen: Boolean = false,
    val missingAppPrompt: Pair<String, List<String>>? = null,
    val notesContent: String = "",
    val reminders: List<Pair<String, Boolean>> = emptyList(),
    val safTreeUri: String? = null
)

class SequoiaViewModel(
    private val appContext: Context,
    private val repository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SequoiaUiState())
    val uiState: StateFlow<SequoiaUiState> = _uiState.asStateFlow()

    private var zCounter = 10

    init {
        refreshAppsAndHomeStatus()

        viewModelScope.launch {
            repository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }

        viewModelScope.launch {
            repository.pinnedDockPackagesFlow.collect { pinned ->
                _uiState.update { it.copy(pinnedDockPackages = pinned) }
            }
        }

        viewModelScope.launch {
            repository.launchpadOrderFlow.collect { order ->
                _uiState.update { it.copy(launchpadOrder = order) }
            }
        }

        viewModelScope.launch {
            repository.notesFlow.collect { notes ->
                _uiState.update { it.copy(notesContent = notes) }
            }
        }

        viewModelScope.launch {
            repository.remindersFlow.collect { reminders ->
                _uiState.update { it.copy(reminders = reminders) }
            }
        }

        viewModelScope.launch {
            repository.trashItemsFlow.collect { trash ->
                _uiState.update { it.copy(trashItems = trash) }
            }
        }

        viewModelScope.launch {
            repository.safTreeUriFlow.collect { uri ->
                _uiState.update { it.copy(safTreeUri = uri) }
            }
        }

        viewModelScope.launch {
            combine(
                repository.desktopItemsFlow,
                _uiState.map { it.installedApps }.distinctUntilChanged()
            ) { savedItems, apps ->
                if (savedItems != null) {
                    savedItems
                } else if (apps.isNotEmpty()) {
                    val defaults = buildDefaultDesktopItems(apps)
                    repository.saveDesktopItems(defaults)
                    defaults
                } else {
                    emptyList()
                }
            }.collect { items ->
                _uiState.update { it.copy(desktopItems = items) }
            }
        }
    }

    fun refreshAppsAndHomeStatus() {
        viewModelScope.launch {
            val isHome = AndroidSystemBridge.isDefaultHomeLauncher(appContext)
            val apps = AndroidSystemBridge.loadInstalledApps(appContext)
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    isLoadingApps = false,
                    isDefaultHomeLauncher = isHome
                )
            }
        }
    }

    private fun buildDefaultDesktopItems(apps: List<InstalledAppInfo>): List<DesktopItem> {
        val result = mutableListOf<DesktopItem>()
        result.add(
            DesktopItem(
                id = "folder_work",
                title = "Рабочие файлы",
                type = DesktopItemType.FOLDER,
                folderItems = apps.take(4).map { it.packageName },
                xDp = 28f,
                yDp = 175f
            )
        )
        apps.take(8).forEachIndexed { index, app ->
            val col = index / 4
            val row = index % 4
            result.add(
                DesktopItem(
                    id = "shortcut_${app.packageName}",
                    title = app.name,
                    type = DesktopItemType.APP_SHORTCUT,
                    packageName = app.packageName,
                    xDp = 28f + col * 104f,
                    yDp = 280f + row * 102f
                )
            )
        }
        return result
    }

    fun updateSettings(transform: (SequoiaSettings) -> SequoiaSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun completeOnboarding() {
        updateSettings { it.copy(onboardingCompleted = true) }
    }

    fun reopenSetupWizard() {
        updateSettings { it.copy(onboardingCompleted = false) }
    }

    fun moveDesktopItem(id: String, newXDp: Float, newYDp: Float) {
        val updated = _uiState.value.desktopItems.map { item ->
            if (item.id == id) item.copy(xDp = newXDp.coerceAtLeast(8f), yDp = newYDp.coerceAtLeast(36f))
            else item
        }
        _uiState.update { it.copy(desktopItems = updated) }
        viewModelScope.launch { repository.saveDesktopItems(updated) }
    }

    fun createDesktopFolder(title: String = "Новая папка", xDp: Float = 140f, yDp: Float = 180f) {
        val newFolder = DesktopItem(
            id = "folder_${UUID.randomUUID()}",
            title = title,
            type = DesktopItemType.FOLDER,
            folderItems = emptyList(),
            xDp = xDp,
            yDp = yDp
        )
        val updated = _uiState.value.desktopItems + newFolder
        _uiState.update { it.copy(desktopItems = updated) }
        viewModelScope.launch { repository.saveDesktopItems(updated) }
    }

    fun addAppToDesktop(app: InstalledAppInfo) {
        if (_uiState.value.desktopItems.any { it.packageName == app.packageName }) return
        val count = _uiState.value.desktopItems.size
        val item = DesktopItem(
            id = "shortcut_${app.packageName}_${System.currentTimeMillis()}",
            title = app.name,
            type = DesktopItemType.APP_SHORTCUT,
            packageName = app.packageName,
            xDp = 40f + (count % 5) * 105f,
            yDp = 180f + (count / 5) * 105f
        )
        val updated = _uiState.value.desktopItems + item
        _uiState.update { it.copy(desktopItems = updated) }
        viewModelScope.launch { repository.saveDesktopItems(updated) }
    }

    fun renameDesktopItem(id: String, newTitle: String) {
        if (newTitle.isBlank()) return
        val updated = _uiState.value.desktopItems.map {
            if (it.id == id) it.copy(title = newTitle.trim()) else it
        }
        _uiState.update { it.copy(desktopItems = updated) }
        viewModelScope.launch { repository.saveDesktopItems(updated) }
    }

    fun moveDesktopItemToTrash(id: String) {
        val target = _uiState.value.desktopItems.find { it.id == id } ?: return
        val updatedDesktop = _uiState.value.desktopItems.filterNot { it.id == id }
        val updatedTrash = _uiState.value.trashItems + target
        _uiState.update { it.copy(desktopItems = updatedDesktop, trashItems = updatedTrash) }
        viewModelScope.launch {
            repository.saveDesktopItems(updatedDesktop)
            repository.saveTrashItems(updatedTrash)
        }
    }

    fun restoreFromTrash(id: String) {
        val target = _uiState.value.trashItems.find { it.id == id } ?: return
        val updatedTrash = _uiState.value.trashItems.filterNot { it.id == id }
        val updatedDesktop = _uiState.value.desktopItems + target
        _uiState.update { it.copy(desktopItems = updatedDesktop, trashItems = updatedTrash) }
        viewModelScope.launch {
            repository.saveDesktopItems(updatedDesktop)
            repository.saveTrashItems(updatedTrash)
        }
    }

    fun emptyTrashConfirmed() {
        _uiState.update { it.copy(trashItems = emptyList()) }
        viewModelScope.launch { repository.saveTrashItems(emptyList()) }
    }

    fun arrangeDesktopIcons() {
        val arranged = _uiState.value.desktopItems.mapIndexed { idx, item ->
            val col = idx / 5
            val row = idx % 5
            item.copy(xDp = 28f + col * 106f, yDp = 180f + row * 104f)
        }
        _uiState.update { it.copy(desktopItems = arranged) }
        viewModelScope.launch { repository.saveDesktopItems(arranged) }
    }

    fun togglePinToDock(packageName: String) {
        val current = _uiState.value.pinnedDockPackages.toMutableList()
        if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
        _uiState.update { it.copy(pinnedDockPackages = current) }
        viewModelScope.launch { repository.savePinnedDockPackages(current) }
    }

    fun swapLaunchpadApps(fromPkg: String, toPkg: String) {
        val base = _uiState.value.launchpadOrder.ifEmpty {
            _uiState.value.installedApps.map { it.packageName }
        }.toMutableList()
        val fromIdx = base.indexOf(fromPkg)
        val toIdx = base.indexOf(toPkg)
        if (fromIdx >= 0 && toIdx >= 0 && fromIdx != toIdx) {
            val item = base.removeAt(fromIdx)
            base.add(toIdx, item)
            _uiState.update { it.copy(launchpadOrder = base) }
            viewModelScope.launch { repository.saveLaunchpadOrder(base) }
        }
    }

    fun openInternalWindow(
        appType: InternalAppType,
        payloadTitle: String = "",
        payloadText: String = ""
    ) {
        val existing = _uiState.value.windows.find { it.appType == appType && payloadTitle.isEmpty() }
        zCounter++
        if (existing != null) {
            val updated = _uiState.value.windows.map {
                if (it.id == existing.id) it.copy(isMinimized = false, zIndex = zCounter) else it
            }
            _uiState.update {
                it.copy(
                    windows = updated,
                    activeWindowId = existing.id,
                    isLaunchpadOpen = false,
                    isSpotlightOpen = false,
                    isControlCenterOpen = false
                )
            }
            return
        }

        val offset = (_uiState.value.windows.size % 5) * 28f
        val (defaultW, defaultH) = when (appType) {
            InternalAppType.FINDER -> 760f to 480f
            InternalAppType.SETTINGS -> 740f to 500f
            InternalAppType.NOTES -> 560f to 410f
            InternalAppType.REMINDERS -> 460f to 400f
            InternalAppType.ABOUT_MAC -> 480f to 340f
            InternalAppType.TRASH -> 520f to 380f
            InternalAppType.TEXT_VIEWER -> 620f to 440f
        }

        val win = DesktopWindowState(
            id = "win_${appType.name}_${System.currentTimeMillis()}",
            appType = appType,
            title = payloadTitle.ifBlank { appType.title },
            xDp = 160f + offset,
            yDp = 46f + offset,
            widthDp = defaultW,
            heightDp = defaultH,
            zIndex = zCounter,
            payloadText = payloadText,
            payloadTitle = payloadTitle
        )
        _uiState.update {
            it.copy(
                windows = it.windows + win,
                activeWindowId = win.id,
                isLaunchpadOpen = false,
                isSpotlightOpen = false,
                isControlCenterOpen = false
            )
        }
    }

    fun focusWindow(id: String) {
        zCounter++
        val updated = _uiState.value.windows.map {
            if (it.id == id) it.copy(isMinimized = false, zIndex = zCounter) else it
        }
        _uiState.update { it.copy(windows = updated, activeWindowId = id) }
    }

    fun closeWindow(id: String) {
        val remaining = _uiState.value.windows.filterNot { it.id == id }
        val nextActive = remaining.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }?.id
        _uiState.update { it.copy(windows = remaining, activeWindowId = nextActive) }
    }

    fun minimizeWindow(id: String) {
        val updated = _uiState.value.windows.map {
            if (it.id == id) it.copy(isMinimized = true) else it
        }
        val nextActive = updated.filterNot { it.isMinimized }.maxByOrNull { it.zIndex }?.id
        _uiState.update { it.copy(windows = updated, activeWindowId = nextActive) }
    }

    fun toggleMaximizeWindow(id: String) {
        zCounter++
        val updated = _uiState.value.windows.map {
            if (it.id == id) it.copy(isMaximized = !it.isMaximized, zIndex = zCounter) else it
        }
        _uiState.update { it.copy(windows = updated, activeWindowId = id) }
    }

    fun moveWindow(id: String, dxDp: Float, dyDp: Float) {
        val updated = _uiState.value.windows.map {
            if (it.id == id && !it.isMaximized) {
                it.copy(
                    xDp = (it.xDp + dxDp).coerceIn(-200f, 1400f),
                    yDp = (it.yDp + dyDp).coerceIn(28f, 900f)
                )
            } else it
        }
        _uiState.update { it.copy(windows = updated) }
    }

    fun resizeWindow(id: String, dwDp: Float, dhDp: Float) {
        val updated = _uiState.value.windows.map {
            if (it.id == id && !it.isMaximized) {
                it.copy(
                    widthDp = (it.widthDp + dwDp).coerceIn(360f, 1600f),
                    heightDp = (it.heightDp + dhDp).coerceIn(240f, 1000f)
                )
            } else it
        }
        _uiState.update { it.copy(windows = updated) }
    }

    fun cycleWindowsAltTab() {
        val list = _uiState.value.windows
        if (list.isEmpty()) return
        val currentIdx = list.indexOfFirst { it.id == _uiState.value.activeWindowId }
        val nextWin = list[(currentIdx + 1) % list.size]
        focusWindow(nextWin.id)
        _uiState.update { it.copy(isWindowSwitcherOpen = true) }
    }

    fun dismissWindowSwitcher() {
        _uiState.update { it.copy(isWindowSwitcherOpen = false) }
    }

    fun setLaunchpadOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isLaunchpadOpen = open,
                isSpotlightOpen = false,
                isControlCenterOpen = false
            )
        }
    }

    fun setSpotlightOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isSpotlightOpen = open,
                isLaunchpadOpen = false,
                isControlCenterOpen = false
            )
        }
    }

    fun setControlCenterOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isControlCenterOpen = open,
                isSpotlightOpen = false
            )
        }
    }

    fun closeAllOverlays() {
        _uiState.update {
            it.copy(
                isLaunchpadOpen = false,
                isSpotlightOpen = false,
                isControlCenterOpen = false,
                isWindowSwitcherOpen = false,
                missingAppPrompt = null
            )
        }
    }

    fun launchAndroidAppOrPrompt(label: String, candidatePackages: List<String>) {
        val installed = _uiState.value.installedApps
        val matched = candidatePackages.firstOrNull { pkg ->
            installed.any { it.packageName == pkg }
        }
        if (matched != null) {
            AndroidSystemBridge.launchApp(
                appContext,
                matched,
                splitScreen = _uiState.value.settings.enableSplitScreenLaunch
            )
        } else {
            _uiState.update { it.copy(missingAppPrompt = label to candidatePackages) }
        }
    }

    fun dismissMissingAppPrompt() {
        _uiState.update { it.copy(missingAppPrompt = null) }
    }

    fun updateNotes(text: String) {
        _uiState.update { it.copy(notesContent = text) }
        viewModelScope.launch { repository.saveNotes(text) }
    }

    fun addReminder(text: String) {
        if (text.isBlank()) return
        val updated = _uiState.value.reminders + (text.trim() to false)
        _uiState.update { it.copy(reminders = updated) }
        viewModelScope.launch { repository.saveReminders(updated) }
    }

    fun toggleReminder(index: Int) {
        val updated = _uiState.value.reminders.mapIndexed { i, pair ->
            if (i == index) pair.first to !pair.second else pair
        }
        _uiState.update { it.copy(reminders = updated) }
        viewModelScope.launch { repository.saveReminders(updated) }
    }

    fun setSafTreeUri(uri: String?) {
        _uiState.update { it.copy(safTreeUri = uri) }
        viewModelScope.launch { repository.saveSafTreeUri(uri) }
    }
}

class SequoiaViewModelFactory(
    private val context: Context,
    private val repository: PreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return SequoiaViewModel(context.applicationContext, repository) as T
    }
}
