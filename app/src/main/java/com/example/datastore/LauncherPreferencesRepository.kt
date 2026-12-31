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

// LT Browser DataStore Models
enum class BrowserSearchEngine(val displayName: String, val queryPrefix: String, val homeUrl: String) {
    GOOGLE("Google", "https://www.google.com/search?q=", "https://www.google.com"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=", "https://duckduckgo.com"),
    BING("Bing", "https://www.bing.com/search?q=", "https://www.bing.com"),
    BRAVE("Brave Search", "https://search.brave.com/search?q=", "https://search.brave.com"),
}

enum class BrowserNewTabMode(val label: String) {
    SPEED_DIAL("Speed Dial + Bookmarks"),
    MINIMAL_SEARCH("Clean Minimal Search"),
    CUSTOM_URL("Custom Homepage URL"),
}

enum class BrowserThemeMode(val label: String) {
    FOLLOW_LAUNCHER("Follow Launcher"),
    DARK("Dark"),
    LIGHT("Light"),
}

data class BrowserBookmark(
    val id: String,
    val title: String,
    val url: String,
    val createdAtMillis: Long,
)

data class BrowserHistoryItem(
    val id: String,
    val title: String,
    val url: String,
    val visitedAtMillis: Long,
)

data class BrowserDownloadRecord(
    val id: String,
    val downloadManagerId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val sizeBytes: Long,
    val timestampMillis: Long,
    val status: String,
)

data class SavedBrowserTab(
    val title: String,
    val url: String,
    val isDesktopMode: Boolean = false,
)

data class BrowserSettings(
    val defaultSearchEngine: BrowserSearchEngine = BrowserSearchEngine.GOOGLE,
    val newTabMode: BrowserNewTabMode = BrowserNewTabMode.SPEED_DIAL,
    val customHomepageUrl: String = "https://www.google.com",
    val maxActiveWebViews: Int = 3,
    val themeMode: BrowserThemeMode = BrowserThemeMode.FOLLOW_LAUNCHER,
    val javaScriptEnabled: Boolean = true,
    val cookiesEnabled: Boolean = true,
    val thirdPartyCookiesEnabled: Boolean = false,
    val confirmDownloads: Boolean = true,
    val desktopModeDefault: Boolean = false,
    val restoreTabsOnStartup: Boolean = true,
)

fun defaultBrowserBookmarks(): List<BrowserBookmark> = listOf(
    BrowserBookmark("bm_google", "Google", "https://www.google.com", 1L),
    BrowserBookmark("bm_wiki", "Wikipedia", "https://www.wikipedia.org", 2L),
    BrowserBookmark("bm_github", "GitHub", "https://github.com", 3L),
    BrowserBookmark("bm_android", "Android Developers", "https://developer.android.com", 4L),
    BrowserBookmark("bm_ddg", "DuckDuckGo", "https://duckduckgo.com", 5L),
    BrowserBookmark("bm_youtube", "YouTube", "https://m.youtube.com", 6L),
)

data class DesktopShortcut(
    val id: String,
    val label: String,
    val kind: ShortcutKind,
    val target: String,
    val xDp: Float,
    val yDp: Float,
    val folderItems: List<String> = emptyList(),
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
    val dateIso: String,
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
        "builtin:BROWSER",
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
    val browserSettings: BrowserSettings = BrowserSettings(),
    val browserBookmarks: List<BrowserBookmark> = defaultBrowserBookmarks(),
    val browserHistory: List<BrowserHistoryItem> = emptyList(),
    val browserDownloads: List<BrowserDownloadRecord> = emptyList(),
    val savedBrowserTabs: List<SavedBrowserTab> = emptyList(),
)

fun defaultDesktopShortcuts(): List<DesktopShortcut> = listOf(
    DesktopShortcut("sc_browser", "LT Browser", ShortcutKind.BUILT_IN, "BROWSER", 12f, 118f),
    DesktopShortcut("sc_explorer", "File Explorer", ShortcutKind.BUILT_IN, "FILE_EXPLORER", 12f, 222f),
    DesktopShortcut("sc_settings", "Settings", ShortcutKind.BUILT_IN, "SETTINGS", 12f, 326f),
    DesktopShortcut("sc_notepad", "Notepad", ShortcutKind.BUILT_IN, "NOTEPAD", 104f, 118f),
    DesktopShortcut("sc_calc", "Calculator", ShortcutKind.BUILT_IN, "CALCULATOR", 104f, 222f),
    DesktopShortcut("sc_images", "Gallery", ShortcutKind.BUILT_IN, "IMAGE_VIEWER", 104f, 326f),
    DesktopShortcut("sc_sysinfo", "This Device", ShortcutKind.BUILT_IN, "SYSTEM_INFO", 104f, 430f),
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
        content = "Built by LT Tapu Sutradhar.\n\n• Open LT Browser from the desktop, Start Menu, or taskbar for tabbed HTTPS browsing.\n• Long-press the desktop to refresh, create folders, or personalize.\n• Drag any desktop icon or built-in window title bar to reposition.\n• Open Settings > System to set this as your default Android Home launcher or return to your previous launcher.\n• Your notes, settings, and layouts stay 100% local on this device.",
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
        // LT Browser keys
        val BROWSER_SETTINGS = stringPreferencesKey("lt_browser_settings_json")
        val BROWSER_BOOKMARKS = stringPreferencesKey("lt_browser_bookmarks_json")
        val BROWSER_HISTORY = stringPreferencesKey("lt_browser_history_json")
        val BROWSER_DOWNLOADS = stringPreferencesKey("lt_browser_downloads_json")
        val BROWSER_SAVED_TABS = stringPreferencesKey("lt_browser_saved_tabs_json")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launcherDataStore.data.map { prefs ->
        val defaultSettings = LauncherSettings()
        val rawPins = prefs[Keys.PINNED_APPS]?.let(::decodeStringList) ?: defaultSettings.pinnedApps
        val normalizedPins = if (rawPins.contains("builtin:BROWSER")) rawPins else listOf("builtin:BROWSER") + rawPins

        val rawShortcuts = prefs[Keys.DESKTOP_SHORTCUTS]?.let(::decodeShortcuts) ?: defaultSettings.desktopShortcuts
        val normalizedShortcuts = if (rawShortcuts.any { it.kind == ShortcutKind.BUILT_IN && it.target == "BROWSER" }) {
            rawShortcuts
        } else {
            listOf(DesktopShortcut("sc_browser", "LT Browser", ShortcutKind.BUILT_IN, "BROWSER", 196f, 118f)) + rawShortcuts
        }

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
            pinnedApps = normalizedPins,
            hiddenApps = prefs[Keys.HIDDEN_APPS] ?: defaultSettings.hiddenApps,
            recentActions = prefs[Keys.RECENT_ACTIONS]?.let(::decodeStringList) ?: defaultSettings.recentActions,
            desktopShortcuts = normalizedShortcuts,
            notes = prefs[Keys.NOTES]?.let(::decodeNotes) ?: defaultSettings.notes,
            calendarEvents = prefs[Keys.CALENDAR_EVENTS]?.let(::decodeEvents) ?: emptyList(),
            showWelcomeBanner = prefs[Keys.SHOW_WELCOME] ?: true,
            browserSettings = prefs[Keys.BROWSER_SETTINGS]?.let(::decodeBrowserSettings) ?: BrowserSettings(),
            browserBookmarks = prefs[Keys.BROWSER_BOOKMARKS]?.let(::decodeBookmarks) ?: defaultBrowserBookmarks(),
            browserHistory = prefs[Keys.BROWSER_HISTORY]?.let(::decodeHistory) ?: emptyList(),
            browserDownloads = prefs[Keys.BROWSER_DOWNLOADS]?.let(::decodeDownloads) ?: emptyList(),
            savedBrowserTabs = prefs[Keys.BROWSER_SAVED_TABS]?.let(::decodeSavedTabs) ?: emptyList(),
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.launcherDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setWallpaperPreset(id: String) = context.launcherDataStore.edit {
        it[Keys.WALLPAPER_PRESET] = id
        it.remove(Keys.CUSTOM_WALLPAPER_PATH)
    }
    suspend fun setCustomWallpaperPath(path: String) = context.launcherDataStore.edit {
        it[Keys.CUSTOM_WALLPAPER_PATH] = path
        it[Keys.WALLPAPER_PRESET] = "custom"
    }
    suspend fun setWallpaperScaleMode(mode: WallpaperScaleMode) = context.launcherDataStore.edit { it[Keys.WALLPAPER_SCALE_MODE] = mode.name }
    suspend fun setWallpaperDimAlpha(alpha: Float) = context.launcherDataStore.edit { it[Keys.WALLPAPER_DIM_ALPHA] = alpha.coerceIn(0f, 0.5f) }
    suspend fun setIconSize(size: IconSizePreset) = context.launcherDataStore.edit { it[Keys.ICON_SIZE] = size.name }
    suspend fun setTaskbarAlignment(alignment: TaskbarAlignment) = context.launcherDataStore.edit { it[Keys.TASKBAR_ALIGNMENT] = alignment.name }
    suspend fun setTaskbarVisible(visible: Boolean) = context.launcherDataStore.edit { it[Keys.TASKBAR_VISIBLE] = visible }
    suspend fun setTaskbarAutoHide(autoHide: Boolean) = context.launcherDataStore.edit { it[Keys.TASKBAR_AUTO_HIDE] = autoHide }
    suspend fun setStartMenuLayout(layout: StartMenuLayout) = context.launcherDataStore.edit { it[Keys.START_MENU_LAYOUT] = layout.name }
    suspend fun setAnimationsEnabled(enabled: Boolean) = context.launcherDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    suspend fun setUse24HourClock(use24h: Boolean) = context.launcherDataStore.edit { it[Keys.USE_24_HOUR_CLOCK] = use24h }
    suspend fun setShowDesktopClock(show: Boolean) = context.launcherDataStore.edit { it[Keys.SHOW_DESKTOP_CLOCK] = show }
    suspend fun setLanguageLabel(label: String) = context.launcherDataStore.edit { it[Keys.LANGUAGE_LABEL] = label }
    suspend fun setPinnedApps(list: List<String>) = context.launcherDataStore.edit { it[Keys.PINNED_APPS] = encodeStringList(list) }
    suspend fun setHiddenApps(set: Set<String>) = context.launcherDataStore.edit { it[Keys.HIDDEN_APPS] = set }
    suspend fun setRecentActions(list: List<String>) = context.launcherDataStore.edit { it[Keys.RECENT_ACTIONS] = encodeStringList(list.take(12)) }
    suspend fun setDesktopShortcuts(list: List<DesktopShortcut>) = context.launcherDataStore.edit { it[Keys.DESKTOP_SHORTCUTS] = encodeShortcuts(list) }
    suspend fun setNotes(list: List<NoteItem>) = context.launcherDataStore.edit { it[Keys.NOTES] = encodeNotes(list) }
    suspend fun setCalendarEvents(list: List<CalendarEventItem>) = context.launcherDataStore.edit { it[Keys.CALENDAR_EVENTS] = encodeEvents(list) }
    suspend fun dismissWelcomeBanner() = context.launcherDataStore.edit { it[Keys.SHOW_WELCOME] = false }
    suspend fun resetAllSettings() = context.launcherDataStore.edit { it.clear() }

    // LT Browser Persistence
    suspend fun setBrowserSettings(settings: BrowserSettings) = context.launcherDataStore.edit {
        it[Keys.BROWSER_SETTINGS] = encodeBrowserSettings(settings)
    }
    suspend fun setBrowserBookmarks(list: List<BrowserBookmark>) = context.launcherDataStore.edit {
        it[Keys.BROWSER_BOOKMARKS] = encodeBookmarks(list)
    }
    suspend fun setBrowserHistory(list: List<BrowserHistoryItem>) = context.launcherDataStore.edit {
        it[Keys.BROWSER_HISTORY] = encodeHistory(list.take(120))
    }
    suspend fun setBrowserDownloads(list: List<BrowserDownloadRecord>) = context.launcherDataStore.edit {
        it[Keys.BROWSER_DOWNLOADS] = encodeDownloads(list.take(80))
    }
    suspend fun setSavedBrowserTabs(list: List<SavedBrowserTab>) = context.launcherDataStore.edit {
        it[Keys.BROWSER_SAVED_TABS] = encodeSavedTabs(list.take(12))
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
            arr.put(
                JSONObject().apply {
                    put("id", sc.id)
                    put("label", sc.label)
                    put("kind", sc.kind.name)
                    put("target", sc.target)
                    put("xDp", sc.xDp.toDouble())
                    put("yDp", sc.yDp.toDouble())
                    put("folderItems", JSONArray().apply { sc.folderItems.forEach { put(it) } })
                }
            )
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

    private fun encodeBrowserSettings(s: BrowserSettings): String = JSONObject().apply {
        put("defaultSearchEngine", s.defaultSearchEngine.name)
        put("newTabMode", s.newTabMode.name)
        put("customHomepageUrl", s.customHomepageUrl)
        put("maxActiveWebViews", s.maxActiveWebViews.coerceIn(2, 4))
        put("themeMode", s.themeMode.name)
        put("javaScriptEnabled", s.javaScriptEnabled)
        put("cookiesEnabled", s.cookiesEnabled)
        put("thirdPartyCookiesEnabled", s.thirdPartyCookiesEnabled)
        put("confirmDownloads", s.confirmDownloads)
        put("desktopModeDefault", s.desktopModeDefault)
        put("restoreTabsOnStartup", s.restoreTabsOnStartup)
    }.toString()

    private fun decodeBrowserSettings(json: String): BrowserSettings = runCatching {
        val obj = JSONObject(json)
        BrowserSettings(
            defaultSearchEngine = runCatching { BrowserSearchEngine.valueOf(obj.getString("defaultSearchEngine")) }
                .getOrDefault(BrowserSearchEngine.GOOGLE),
            newTabMode = runCatching { BrowserNewTabMode.valueOf(obj.getString("newTabMode")) }
                .getOrDefault(BrowserNewTabMode.SPEED_DIAL),
            customHomepageUrl = obj.optString("customHomepageUrl", "https://www.google.com"),
            maxActiveWebViews = obj.optInt("maxActiveWebViews", 3).coerceIn(2, 4),
            themeMode = runCatching { BrowserThemeMode.valueOf(obj.getString("themeMode")) }
                .getOrDefault(BrowserThemeMode.FOLLOW_LAUNCHER),
            javaScriptEnabled = obj.optBoolean("javaScriptEnabled", true),
            cookiesEnabled = obj.optBoolean("cookiesEnabled", true),
            thirdPartyCookiesEnabled = obj.optBoolean("thirdPartyCookiesEnabled", false),
            confirmDownloads = obj.optBoolean("confirmDownloads", true),
            desktopModeDefault = obj.optBoolean("desktopModeDefault", false),
            restoreTabsOnStartup = obj.optBoolean("restoreTabsOnStartup", true),
        )
    }.getOrDefault(BrowserSettings())

    private fun encodeBookmarks(list: List<BrowserBookmark>): String = JSONArray().apply {
        list.forEach { bm ->
            put(
                JSONObject().apply {
                    put("id", bm.id)
                    put("title", bm.title)
                    put("url", bm.url)
                    put("createdAtMillis", bm.createdAtMillis)
                }
            )
        }
    }.toString()

    private fun decodeBookmarks(json: String): List<BrowserBookmark> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BrowserBookmark(
                id = obj.getString("id"),
                title = obj.getString("title"),
                url = obj.getString("url"),
                createdAtMillis = obj.optLong("createdAtMillis", 0L),
            )
        }
    }.getOrDefault(defaultBrowserBookmarks())

    private fun encodeHistory(list: List<BrowserHistoryItem>): String = JSONArray().apply {
        list.forEach { h ->
            put(
                JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("url", h.url)
                    put("visitedAtMillis", h.visitedAtMillis)
                }
            )
        }
    }.toString()

    private fun decodeHistory(json: String): List<BrowserHistoryItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BrowserHistoryItem(
                id = obj.getString("id"),
                title = obj.getString("title"),
                url = obj.getString("url"),
                visitedAtMillis = obj.optLong("visitedAtMillis", 0L),
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeDownloads(list: List<BrowserDownloadRecord>): String = JSONArray().apply {
        list.forEach { d ->
            put(
                JSONObject().apply {
                    put("id", d.id)
                    put("downloadManagerId", d.downloadManagerId)
                    put("fileName", d.fileName)
                    put("url", d.url)
                    put("mimeType", d.mimeType)
                    put("sizeBytes", d.sizeBytes)
                    put("timestampMillis", d.timestampMillis)
                    put("status", d.status)
                }
            )
        }
    }.toString()

    private fun decodeDownloads(json: String): List<BrowserDownloadRecord> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BrowserDownloadRecord(
                id = obj.getString("id"),
                downloadManagerId = obj.optLong("downloadManagerId", -1L),
                fileName = obj.getString("fileName"),
                url = obj.getString("url"),
                mimeType = obj.optString("mimeType", ""),
                sizeBytes = obj.optLong("sizeBytes", 0L),
                timestampMillis = obj.optLong("timestampMillis", 0L),
                status = obj.optString("status", "Started"),
            )
        }
    }.getOrDefault(emptyList())

    private fun encodeSavedTabs(list: List<SavedBrowserTab>): String = JSONArray().apply {
        list.forEach { t ->
            put(
                JSONObject().apply {
                    put("title", t.title)
                    put("url", t.url)
                    put("isDesktopMode", t.isDesktopMode)
                }
            )
        }
    }.toString()

    private fun decodeSavedTabs(json: String): List<SavedBrowserTab> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            SavedBrowserTab(
                title = obj.optString("title", "Tab"),
                url = obj.optString("url", ""),
                isDesktopMode = obj.optBoolean("isDesktopMode", false),
            )
        }
    }.getOrDefault(emptyList())
}
