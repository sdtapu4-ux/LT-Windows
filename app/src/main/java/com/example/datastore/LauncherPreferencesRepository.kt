package com.example.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lt_win11_launcher_prefs"
)

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class TaskbarAlignment { CENTER, LEFT }
enum class StartMenuLayout { DEFAULT, MORE_PINS, MORE_RECOMMENDATIONS }
enum class IconSizePreset(val dpSize: Float, val cellWidthDp: Float, val cellHeightDp: Float, val label: String) {
    SMALL(40f, 76f, 84f, "Small"),
    MEDIUM(48f, 84f, 94f, "Medium"),
    LARGE(56f, 96f, 108f, "Large"),
}
enum class WallpaperScaleMode(val label: String) {
    FILL("Fill (Crop)"),
    FIT("Fit"),
}

data class DesktopShortcut(
    val id: String,
    val label: String,
    val kind: ShortcutKind,
    val target: String, // packageName for ANDROID_APP, WindowType name for BUILT_IN, folderId for FOLDER
    val xDp: Float,
    val yDp: Float,
    val folderItems: List<String> = emptyList(), // list of packageNames or built-in keys
)

enum class ShortcutKind {
    BUILT_IN,
    ANDROID_APP,
    FOLDER,
}

data class NoteItem(
    val id: String,
    val title: String,
    val content: String,
    val updatedAtMillis: Long,
)

data class CalendarEventItem(
    val id: String,
    val dateIso: String, // yyyy-MM-dd
    val title: String,
)

data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val wallpaperPresetId: String = "azure",
    val customWallpaperPath: String? = null,
    val wallpaperScaleMode: WallpaperScaleMode = WallpaperScaleMode.FILL,
    val wallpaperDimAlpha: Float = 0.08f,
    val iconSize: IconSizePreset = IconSizePreset.MEDIUM,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val taskbarVisible: Boolean = true,
    val taskbarAutoHide: Boolean = false,
    val startMenuLayout: StartMenuLayout = StartMenuLayout.DEFAULT,
    val animationsEnabled: Boolean = true,
    val use24HourClock: Boolean = false,
    val showDesktopClockWidget: Boolean = true,
    val languageLabel: String = "English",
    val pinnedApps: List<String> = listOf(
        "builtin:FILE_EXPLORER",
        "builtin:SETTINGS",
        "builtin:CALCULATOR",
        "builtin:NOTEPAD",
        "builtin:CLOCK",
        "builtin:CALENDAR",
        "builtin:IMAGE_VIEWER",
        "builtin:SYSTEM_INFO",
    ),
    val hiddenApps: Set<String> = emptySet(),
    val recentActions: List<String> = emptyList(),
    val desktopShortcuts: List<DesktopShortcut> = defaultDesktopShortcuts(),
    val notes: List<NoteItem> = defaultNotes(),
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val showWelcomeBanner: Boolean = true,
)

fun defaultDesktopShortcuts(): List<DesktopShortcut> = listOf(
    DesktopShortcut("sc_explorer", "File Explorer", ShortcutKind.BUILT_IN, "FILE_EXPLORER", 12f, 118f),
    DesktopShortcut("sc_settings", "Settings", ShortcutKind.BUILT_IN, "SETTINGS", 12f, 222f),
    DesktopShortcut("sc_notepad", "Notepad", ShortcutKind.BUILT_IN, "NOTEPAD", 12f, 326f),
    DesktopShortcut("sc_calc", "Calculator", ShortcutKind.BUILT_IN, "CALCULATOR", 104f, 118f),
    DesktopShortcut("sc_images", "Gallery", ShortcutKind.BUILT_IN, "IMAGE_VIEWER", 104f, 222f),
    DesktopShortcut("sc_sysinfo", "This Device", ShortcutKind.BUILT_IN, "SYSTEM_INFO", 104f, 326f),
    DesktopShortcut(
        id = "sc_folder_tools",
        label = "Tools",
        kind = ShortcutKind.FOLDER,
        target = "folder_tools",
        xDp = 12f,
        yDp = 430f,
        folderItems = listOf("builtin:CLOCK", "builtin:CALENDAR", "builtin:CALCULATOR"),
    ),
)

fun defaultNotes(): List<NoteItem> = listOf(
    NoteItem(
        id = "welcome_note",
        title = "Welcome to LT Windows 11 Launcher",
        content = "Built by LT Tapu Sutradhar.\n\n• Long-press the desktop to refresh, create folders, or personalize.\n• Drag any desktop icon or built-in window title bar to reposition.\n• Open Settings > System to set this as your default Android Home launcher or return to your previous launcher.\n• Your notes, settings, and layouts stay 100% local on this device.",
        updatedAtMillis = System.currentTimeMillis(),
    ),
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val WALLPAPER_SCALE_MODE = stringPreferencesKey("wallpaper_scale_mode")
        val WALLPAPER_DIM_ALPHA = floatPreferencesKey("wallpaper_dim_alpha")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val TASKBAR_ALIGNMENT = stringPreferencesKey("taskbar_alignment")
        val TASKBAR_VISIBLE = booleanPreferencesKey("taskbar_visible")
        val TASKBAR_AUTO_HIDE = booleanPreferencesKey("taskbar_auto_hide")
        val START_MENU_LAYOUT = stringPreferencesKey("start_menu_layout")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val USE_24_HOUR_CLOCK = booleanPreferencesKey("use_24_hour_clock")
        val SHOW_DESKTOP_CLOCK = booleanPreferencesKey("show_desktop_clock")
        val LANGUAGE_LABEL = stringPreferencesKey("language_label")
        val PINNED_APPS = stringPreferencesKey("pinned_apps_json")
        val HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
        val RECENT_ACTIONS = stringPreferencesKey("recent_actions_json")
        val DESKTOP_SHORTCUTS = stringPreferencesKey("desktop_shortcuts_json")
        val NOTES = stringPreferencesKey("notes_json")
        val CALENDAR_EVENTS = stringPreferencesKey("calendar_events_json")
        val SHOW_WELCOME = booleanPreferencesKey("show_welcome_banner")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        val defaultSettings = LauncherSettings()
        LauncherSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: defaultSettings.themeMode,
            wallpaperPresetId = prefs[Keys.WALLPAPER_PRESET] ?: defaultSettings.wallpaperPresetId,
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
            wallpaperScaleMode = prefs[Keys.WALLPAPER_SCALE_MODE]?.let {
                runCatching { WallpaperScaleMode.valueOf(it) }.getOrNull()
            } ?: defaultSettings.wallpaperScaleMode,
            wallpaperDimAlpha = prefs[Keys.WALLPAPER_DIM_ALPHA] ?: defaultSettings.wallpaperDimAlpha,
            iconSize = prefs[Keys.ICON_SIZE]?.let { runCatching { IconSizePreset.valueOf(it) }.getOrNull() }
                ?: defaultSettings.iconSize,
            taskbarAlignment = prefs[Keys.TASKBAR_ALIGNMENT]?.let {
                runCatching { TaskbarAlignment.valueOf(it) }.getOrNull()
            } ?: defaultSettings.taskbarAlignment,
            taskbarVisible = prefs[Keys.TASKBAR_VISIBLE] ?: defaultSettings.taskbarVisible,
            taskbarAutoHide = prefs[Keys.TASKBAR_AUTO_HIDE] ?: defaultSettings.taskbarAutoHide,
            startMenuLayout = prefs[Keys.START_MENU_LAYOUT]?.let {
                runCatching { StartMenuLayout.valueOf(it) }.getOrNull()
            } ?: defaultSettings.startMenuLayout,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: defaultSettings.animationsEnabled,
            use24HourClock = prefs[Keys.USE_24_HOUR_CLOCK] ?: defaultSettings.use24HourClock,
            showDesktopClockWidget = prefs[Keys.SHOW_DESKTOP_CLOCK] ?: defaultSettings.showDesktopClockWidget,
            languageLabel = prefs[Keys.LANGUAGE_LABEL] ?: defaultSettings.languageLabel,
            pinnedApps = prefs[Keys.PINNED_APPS]?.let(::decodeStringList) ?: defaultSettings.pinnedApps,
            hiddenApps = prefs[Keys.HIDDEN_APPS] ?: defaultSettings.hiddenApps,
            recentActions = prefs[Keys.RECENT_ACTIONS]?.let(::decodeStringList) ?: defaultSettings.recentActions,
            desktopShortcuts = prefs[Keys.DESKTOP_SHORTCUTS]?.let(::decodeShortcuts)
                ?: defaultSettings.desktopShortcuts,
            notes = prefs[Keys.NOTES]?.let(::decodeNotes) ?: defaultSettings.notes,
            calendarEvents = prefs[Keys.CALENDAR_EVENTS]?.let(::decodeEvents) ?: emptyList(),
            showWelcomeBanner = prefs[Keys.SHOW_WELCOME] ?: true,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.launcherDataStore.edit {
        it[Keys.THEME_MODE] = mode.name
    }

    suspend fun setWallpaperPreset(id: String) = context.launcherDataStore.edit {
        it[Keys.WALLPAPER_PRESET] = id
        it.remove(Keys.CUSTOM_WALLPAPER_PATH)
    }

    suspend fun setCustomWallpaperPath(path: String) = context.launcherDataStore.edit {
        it[Keys.CUSTOM_WALLPAPER_PATH] = path
        it[Keys.WALLPAPER_PRESET] = "custom"
    }

    suspend fun setWallpaperScaleMode(mode: WallpaperScaleMode) = context.launcherDataStore.edit {
        it[Keys.WALLPAPER_SCALE_MODE] = mode.name
    }

    suspend fun setWallpaperDimAlpha(alpha: Float) = context.launcherDataStore.edit {
        it[Keys.WALLPAPER_DIM_ALPHA] = alpha.coerceIn(0f, 0.5f)
    }

    suspend fun setIconSize(size: IconSizePreset) = context.launcherDataStore.edit {
        it[Keys.ICON_SIZE] = size.name
    }

    suspend fun setTaskbarAlignment(alignment: TaskbarAlignment) = context.launcherDataStore.edit {
        it[Keys.TASKBAR_ALIGNMENT] = alignment.name
    }

    suspend fun setTaskbarVisible(visible: Boolean) = context.launcherDataStore.edit {
        it[Keys.TASKBAR_VISIBLE] = visible
    }

    suspend fun setTaskbarAutoHide(autoHide: Boolean) = context.launcherDataStore.edit {
        it[Keys.TASKBAR_AUTO_HIDE] = autoHide
    }

    suspend fun setStartMenuLayout(layout: StartMenuLayout) = context.launcherDataStore.edit {
        it[Keys.START_MENU_LAYOUT] = layout.name
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) = context.launcherDataStore.edit {
        it[Keys.ANIMATIONS_ENABLED] = enabled
    }

    suspend fun setUse24HourClock(use24h: Boolean) = context.launcherDataStore.edit {
        it[Keys.USE_24_HOUR_CLOCK] = use24h
    }

    suspend fun setShowDesktopClock(show: Boolean) = context.launcherDataStore.edit {
        it[Keys.SHOW_DESKTOP_CLOCK] = show
    }

    suspend fun setLanguageLabel(label: String) = context.launcherDataStore.edit {
        it[Keys.LANGUAGE_LABEL] = label
    }

    suspend fun setPinnedApps(list: List<String>) = context.launcherDataStore.edit {
        it[Keys.PINNED_APPS] = encodeStringList(list)
    }

    suspend fun setHiddenApps(set: Set<String>) = context.launcherDataStore.edit {
        it[Keys.HIDDEN_APPS] = set
    }

    suspend fun setRecentActions(list: List<String>) = context.launcherDataStore.edit {
        it[Keys.RECENT_ACTIONS] = encodeStringList(list.take(12))
    }

    suspend fun setDesktopShortcuts(list: List<DesktopShortcut>) = context.launcherDataStore.edit {
        it[Keys.DESKTOP_SHORTCUTS] = encodeShortcuts(list)
    }

    suspend fun setNotes(list: List<NoteItem>) = context.launcherDataStore.edit {
        it[Keys.NOTES] = encodeNotes(list)
    }

    suspend fun setCalendarEvents(list: List<CalendarEventItem>) = context.launcherDataStore.edit {
        it[Keys.CALENDAR_EVENTS] = encodeEvents(list)
    }

    suspend fun dismissWelcomeBanner() = context.launcherDataStore.edit {
        it[Keys.SHOW_WELCOME] = false
    }

    suspend fun resetAllSettings() = context.launcherDataStore.edit {
        it.clear()
    }

    private fun encodeStringList(list: List<String>): String =
        JSONArray().apply { list.forEach { put(it) } }.toString()

    private fun decodeStringList(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { arr.getString(it) }
    }.getOrDefault(emptyList())

    private fun encodeShortcuts(list: List<DesktopShortcut>): String {
        val arr = JSONArray()
        list.forEach { sc ->
            val obj = JSONObject().apply {
                put("id", sc.id)
                put("label", sc.label)
                put("kind", sc.kind.name)
                put("target", sc.target)
                put("xDp", sc.xDp.toDouble())
                put("yDp", sc.yDp.toDouble())
                put("folderItems", JSONArray().apply { sc.folderItems.forEach { put(it) } })
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeShortcuts(json: String): List<DesktopShortcut> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val fArr = obj.optJSONArray("folderItems")
            val items = if (fArr != null) List(fArr.length()) { fArr.getString(it) } else emptyList()
            DesktopShortcut(
                id = obj.getString("id"),
                label = obj.getString("label"),
                kind = ShortcutKind.valueOf(obj.getString("kind")),
                target = obj.getString("target"),
                xDp = obj.getDouble("xDp").toFloat(),
                yDp = obj.getDouble("yDp").toFloat(),
                folderItems = items,
            )
        }
    }.getOrDefault(defaultDesktopShortcuts())

    private fun encodeNotes(list: List<NoteItem>): String {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("content", n.content)
                    put("updatedAtMillis", n.updatedAtMillis)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeNotes(json: String): List<NoteItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            NoteItem(
                id = obj.getString("id"),
                title = obj.getString("title"),
                content = obj.getString("content"),
                updatedAtMillis = obj.getLong("updatedAtMillis"),
            )
        }
    }.getOrDefault(defaultNotes())

    private fun encodeEvents(list: List<CalendarEventItem>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("dateIso", e.dateIso)
                    put("title", e.title)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeEvents(json: String): List<CalendarEventItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            CalendarEventItem(
                id = obj.getString("id"),
                dateIso = obj.getString("dateIso"),
                title = obj.getString("title"),
            )
        }
    }.getOrDefault(emptyList())
}
