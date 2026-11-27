package com.sequoia.desktop.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.sequoia.desktop.core.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sequoia_desktop_prefs")

class PreferencesRepository(private val context: Context) {

    @Volatile
    var lastKnownImmersive: Boolean = true
        private set

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val WALLPAPER = stringPreferencesKey("wallpaper")
        val DOCK_ICON_SIZE = floatPreferencesKey("dock_icon_size")
        val DOCK_OPACITY = floatPreferencesKey("dock_opacity")
        val DOCK_AUTO_HIDE = booleanPreferencesKey("dock_auto_hide")
        val DOCK_POSITION = stringPreferencesKey("dock_position")
        val DESKTOP_ICON_SIZE = floatPreferencesKey("desktop_icon_size")
        val SHOW_DESKTOP_ICONS = booleanPreferencesKey("show_desktop_icons")
        val SHOW_MENU_BAR = booleanPreferencesKey("show_menu_bar")
        val IMMERSIVE_MODE = booleanPreferencesKey("immersive_mode")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val POINTER_SPEED = floatPreferencesKey("pointer_speed")
        val NATURAL_SCROLL = booleanPreferencesKey("natural_scroll")
        val SPLIT_SCREEN = booleanPreferencesKey("split_screen_launch")

        val DESKTOP_ITEMS_JSON = stringPreferencesKey("desktop_items_json")
        val PINNED_DOCK_PACKAGES = stringPreferencesKey("pinned_dock_packages")
        val LAUNCHPAD_ORDER_JSON = stringPreferencesKey("launchpad_order_json")
        val NOTES_CONTENT = stringPreferencesKey("notes_content")
        val REMINDERS_JSON = stringPreferencesKey("reminders_json")
        val TRASH_ITEMS_JSON = stringPreferencesKey("trash_items_json")
        val SAF_TREE_URI = stringPreferencesKey("saf_tree_uri")
        val LAST_BOOT_TIMESTAMP = longPreferencesKey("last_boot_timestamp")
    }

    val settingsFlow: Flow<SequoiaSettings> = context.dataStore.data.map { prefs ->
        val immersive = prefs[Keys.IMMERSIVE_MODE] ?: true
        lastKnownImmersive = immersive
        SequoiaSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            wallpaper = runCatching {
                WallpaperPreset.valueOf(prefs[Keys.WALLPAPER] ?: WallpaperPreset.SEQUOIA_TWILIGHT.name)
            }.getOrDefault(WallpaperPreset.SEQUOIA_TWILIGHT),
            dockIconSizeDp = prefs[Keys.DOCK_ICON_SIZE] ?: 52f,
            dockOpacity = prefs[Keys.DOCK_OPACITY] ?: 0.72f,
            dockAutoHide = prefs[Keys.DOCK_AUTO_HIDE] ?: false,
            dockPosition = runCatching {
                DockPosition.valueOf(prefs[Keys.DOCK_POSITION] ?: DockPosition.BOTTOM.name)
            }.getOrDefault(DockPosition.BOTTOM),
            desktopIconSizeDp = prefs[Keys.DESKTOP_ICON_SIZE] ?: 54f,
            showDesktopIcons = prefs[Keys.SHOW_DESKTOP_ICONS] ?: true,
            showMenuBar = prefs[Keys.SHOW_MENU_BAR] ?: true,
            immersiveMode = immersive,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            uiScale = prefs[Keys.UI_SCALE] ?: 1.0f,
            orientationMode = runCatching {
                OrientationMode.valueOf(prefs[Keys.ORIENTATION_MODE] ?: OrientationMode.LANDSCAPE.name)
            }.getOrDefault(OrientationMode.LANDSCAPE),
            pointerSpeedMultiplier = prefs[Keys.POINTER_SPEED] ?: 1.0f,
            naturalScrolling = prefs[Keys.NATURAL_SCROLL] ?: true,
            enableSplitScreenLaunch = prefs[Keys.SPLIT_SCREEN] ?: false
        )
    }

    val desktopItemsFlow: Flow<List<DesktopItem>?> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.DESKTOP_ITEMS_JSON] ?: return@map null
        parseDesktopItems(raw)
    }

    val pinnedDockPackagesFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.PINNED_DOCK_PACKAGES] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        }.getOrDefault(emptyList())
    }

    val launchpadOrderFlow: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.LAUNCHPAD_ORDER_JSON] ?: return@map emptyList()
        runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx -> arr.getString(idx) }
        }.getOrDefault(emptyList())
    }

    val notesFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.NOTES_CONTENT]
            ?: "Sequoia Notes\n\n• Быстрые заметки для Lenovo Tab M11\n• Поддержка Ctrl+C, Ctrl+V, Ctrl+A, Ctrl+Z"
    }

    val remindersFlow: Flow<List<Pair<String, Boolean>>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.REMINDERS_JSON]
        if (raw.isNullOrBlank()) {
            listOf(
                "Назначить Sequoia Desktop домашним экраном" to true,
                "Настроить размер и автоскрытие Dock" to false,
                "Подключить папку в Finder через SAF" to false
            )
        } else {
            runCatching {
                val arr = JSONArray(raw)
                List(arr.length()) { i ->
                    val obj = arr.getJSONObject(i)
                    obj.getString("text") to obj.getBoolean("done")
                }
            }.getOrDefault(emptyList())
        }
    }

    val trashItemsFlow: Flow<List<DesktopItem>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.TRASH_ITEMS_JSON] ?: return@map emptyList()
        parseDesktopItems(raw)
    }

    val safTreeUriFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[Keys.SAF_TREE_URI]
    }

    suspend fun updateSettings(transform: (SequoiaSettings) -> SequoiaSettings) {
        context.dataStore.edit { prefs ->
            val current = SequoiaSettings(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                darkTheme = prefs[Keys.DARK_THEME] ?: true,
                wallpaper = runCatching {
                    WallpaperPreset.valueOf(prefs[Keys.WALLPAPER] ?: WallpaperPreset.SEQUOIA_TWILIGHT.name)
                }.getOrDefault(WallpaperPreset.SEQUOIA_TWILIGHT),
                dockIconSizeDp = prefs[Keys.DOCK_ICON_SIZE] ?: 52f,
                dockOpacity = prefs[Keys.DOCK_OPACITY] ?: 0.72f,
                dockAutoHide = prefs[Keys.DOCK_AUTO_HIDE] ?: false,
                dockPosition = runCatching {
                    DockPosition.valueOf(prefs[Keys.DOCK_POSITION] ?: DockPosition.BOTTOM.name)
                }.getOrDefault(DockPosition.BOTTOM),
                desktopIconSizeDp = prefs[Keys.DESKTOP_ICON_SIZE] ?: 54f,
                showDesktopIcons = prefs[Keys.SHOW_DESKTOP_ICONS] ?: true,
                showMenuBar = prefs[Keys.SHOW_MENU_BAR] ?: true,
                immersiveMode = prefs[Keys.IMMERSIVE_MODE] ?: true,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                uiScale = prefs[Keys.UI_SCALE] ?: 1.0f,
                orientationMode = runCatching {
                    OrientationMode.valueOf(prefs[Keys.ORIENTATION_MODE] ?: OrientationMode.LANDSCAPE.name)
                }.getOrDefault(OrientationMode.LANDSCAPE),
                pointerSpeedMultiplier = prefs[Keys.POINTER_SPEED] ?: 1.0f,
                naturalScrolling = prefs[Keys.NATURAL_SCROLL] ?: true,
                enableSplitScreenLaunch = prefs[Keys.SPLIT_SCREEN] ?: false
            )
            val updated = transform(current)
            lastKnownImmersive = updated.immersiveMode
            prefs[Keys.ONBOARDING_COMPLETED] = updated.onboardingCompleted
            prefs[Keys.DARK_THEME] = updated.darkTheme
            prefs[Keys.WALLPAPER] = updated.wallpaper.name
            prefs[Keys.DOCK_ICON_SIZE] = updated.dockIconSizeDp
            prefs[Keys.DOCK_OPACITY] = updated.dockOpacity
            prefs[Keys.DOCK_AUTO_HIDE] = updated.dockAutoHide
            prefs[Keys.DOCK_POSITION] = updated.dockPosition.name
            prefs[Keys.DESKTOP_ICON_SIZE] = updated.desktopIconSizeDp
            prefs[Keys.SHOW_DESKTOP_ICONS] = updated.showDesktopIcons
            prefs[Keys.SHOW_MENU_BAR] = updated.showMenuBar
            prefs[Keys.IMMERSIVE_MODE] = updated.immersiveMode
            prefs[Keys.ANIMATIONS_ENABLED] = updated.animationsEnabled
            prefs[Keys.UI_SCALE] = updated.uiScale
            prefs[Keys.ORIENTATION_MODE] = updated.orientationMode.name
            prefs[Keys.POINTER_SPEED] = updated.pointerSpeedMultiplier
            prefs[Keys.NATURAL_SCROLL] = updated.naturalScrolling
            prefs[Keys.SPLIT_SCREEN] = updated.enableSplitScreenLaunch
        }
    }

    suspend fun saveDesktopItems(items: List<DesktopItem>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DESKTOP_ITEMS_JSON] = serializeDesktopItems(items)
        }
    }

    suspend fun saveTrashItems(items: List<DesktopItem>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.TRASH_ITEMS_JSON] = serializeDesktopItems(items)
        }
    }

    suspend fun savePinnedDockPackages(packages: List<String>) {
        context.dataStore.edit { prefs ->
            val arr = JSONArray()
            packages.distinct().forEach { arr.put(it) }
            prefs[Keys.PINNED_DOCK_PACKAGES] = arr.toString()
        }
    }

    suspend fun saveLaunchpadOrder(packages: List<String>) {
        context.dataStore.edit { prefs ->
            val arr = JSONArray()
            packages.distinct().forEach { arr.put(it) }
            prefs[Keys.LAUNCHPAD_ORDER_JSON] = arr.toString()
        }
    }

    suspend fun saveNotes(text: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTES_CONTENT] = text
        }
    }

    suspend fun saveReminders(list: List<Pair<String, Boolean>>) {
        context.dataStore.edit { prefs ->
            val arr = JSONArray()
            list.forEach { (text, done) ->
                arr.put(JSONObject().apply {
                    put("text", text)
                    put("done", done)
                })
            }
            prefs[Keys.REMINDERS_JSON] = arr.toString()
        }
    }

    suspend fun saveSafTreeUri(uriString: String?) {
        context.dataStore.edit { prefs ->
            if (uriString == null) prefs.remove(Keys.SAF_TREE_URI)
            else prefs[Keys.SAF_TREE_URI] = uriString
        }
    }

    suspend fun recordBootCompleted(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_BOOT_TIMESTAMP] = timestamp
        }
    }

    private fun serializeDesktopItems(items: List<DesktopItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("type", item.type.name)
                put("packageName", item.packageName ?: "")
                put("xDp", item.xDp.toDouble())
                put("yDp", item.yDp.toDouble())
                val folderArr = JSONArray()
                item.folderItems.forEach { folderArr.put(it) }
                put("folderItems", folderArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun parseDesktopItems(raw: String): List<DesktopItem> {
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                val fArr = obj.optJSONArray("folderItems")
                val fItems = if (fArr != null) {
                    List(fArr.length()) { i -> fArr.getString(i) }
                } else emptyList()
                DesktopItem(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    type = DesktopItemType.valueOf(obj.getString("type")),
                    packageName = obj.optString("packageName").takeIf { it.isNotBlank() },
                    folderItems = fItems,
                    xDp = obj.optDouble("xDp", 32.0).toFloat(),
                    yDp = obj.optDouble("yDp", 48.0).toFloat()
                )
            }
        }.getOrDefault(emptyList())
    }
}
