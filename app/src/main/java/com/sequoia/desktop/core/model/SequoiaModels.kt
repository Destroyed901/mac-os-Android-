package com.sequoia.desktop.core.model

import androidx.compose.ui.graphics.ImageBitmap

enum class OrientationMode(val label: String) {
    AUTO("Автоповорот"),
    LANDSCAPE("Альбомная (MacBook)"),
    PORTRAIT("Портретная")
}

enum class DockPosition(val label: String) {
    BOTTOM("Снизу"),
    LEFT("Слева"),
    RIGHT("Справа")
}

enum class WallpaperPreset(val title: String, val subtitle: String) {
    SEQUOIA_TWILIGHT("Sequoia Twilight", "Фирменный градиент macOS Sequoia"),
    SEQUOIA_FOREST("Sequoia Dawn", "Глубокий хвойный рассвет"),
    SONOMA_HORIZON("Sonoma Horizon", "Вечерний горизонт Калифорнии"),
    GRAPHITE_PRO("Graphite Studio", "Тёмный графит Pro Display"),
    VENTURA_GLOW("Ventura Glow", "Тёплый абстрактный спектр")
}

data class SequoiaSettings(
    val onboardingCompleted: Boolean = false,
    val darkTheme: Boolean = true,
    val wallpaper: WallpaperPreset = WallpaperPreset.SEQUOIA_TWILIGHT,
    val dockIconSizeDp: Float = 52f,
    val dockOpacity: Float = 0.72f,
    val dockAutoHide: Boolean = false,
    val dockPosition: DockPosition = DockPosition.BOTTOM,
    val desktopIconSizeDp: Float = 54f,
    val showDesktopIcons: Boolean = true,
    val showMenuBar: Boolean = true,
    val immersiveMode: Boolean = true,
    val animationsEnabled: Boolean = true,
    val uiScale: Float = 1.0f,
    val orientationMode: OrientationMode = OrientationMode.LANDSCAPE,
    val pointerSpeedMultiplier: Float = 1.0f,
    val naturalScrolling: Boolean = true,
    val enableSplitScreenLaunch: Boolean = false
)

data class InstalledAppInfo(
    val name: String,
    val packageName: String,
    val icon: ImageBitmap?,
    val isSystemApp: Boolean = false
)

enum class DesktopItemType {
    APP_SHORTCUT,
    FOLDER
}

data class DesktopItem(
    val id: String,
    val title: String,
    val type: DesktopItemType,
    val packageName: String? = null,
    val folderItems: List<String> = emptyList(),
    val xDp: Float = 32f,
    val yDp: Float = 48f
)

enum class InternalAppType(val title: String) {
    FINDER("Finder"),
    NOTES("Notes"),
    REMINDERS("Reminders"),
    SETTINGS("System Settings"),
    ABOUT_MAC("About This Mac"),
    TRASH("Trash"),
    TEXT_VIEWER("TextEdit")
}

data class DesktopWindowState(
    val id: String,
    val appType: InternalAppType,
    val title: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zIndex: Int = 1,
    val payloadText: String = "",
    val payloadTitle: String = ""
)

enum class DockSlotKind {
    INTERNAL_APP,
    ANDROID_APP,
    TRASH
}

data class DockItem(
    val id: String,
    val label: String,
    val kind: DockSlotKind,
    val internalApp: InternalAppType? = null,
    val targetPackages: List<String> = emptyList(),
    val isPinnedSection: Boolean = false
)
