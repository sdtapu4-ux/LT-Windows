package com.example.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AccentPreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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

data class ClipboardEntry(
    val id: String,
    val text: String,
    val timestampMillis: Long,
    val pinned: Boolean = false,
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
    val accentPreset: AccentPreset = AccentPreset.BLUE,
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
    val keyboardShortcutsEnabled: Boolean = true,
    val virtualDesktopCount: Int = 2,
    val virtualDesktopNames: List<String> = listOf("Desktop 1", "Desktop 2"),
    val pinnedApps: List<String> = listOf(
        "builtin:BROWSER",
        "builtin:FILE_EXPLORER",
        "builtin:PAINT",
        "builtin:MEDIA_PLAYER",
        "builtin:IMAGE_VIEWER",
        "builtin:PDF_READER",
        "builtin:TASK_MANAGER",
        "builtin:THEME_STUDIO",
        "builtin:SETTINGS",
        "builtin:WIDGETS_BOARD",
        "builtin:APP_STORE",
        "builtin:NOTEPAD",
    ),
    val hiddenApps: Set<String> = emptySet(),
    val recentActions: List<String> = emptyList(),
    val desktopShortcuts: List<DesktopShortcut> = defaultDesktopShortcuts(),
    val notes: List<NoteItem> = defaultNotes(),
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val clipboardHistory: List<ClipboardEntry> = emptyList(),
    val clipboardPaused: Boolean = false,
    val showWelcomeBanner: Boolean = true,
    val browserSettings: BrowserSettings = BrowserSettings(),
    val browserBookmarks: List<BrowserBookmark> = defaultBrowserBookmarks(),
    val browserHistory: List<BrowserHistoryItem> = emptyList(),
    val browserDownloads: List<BrowserDownloadRecord> = emptyList(),
    val savedBrowserTabs: List<SavedBrowserTab> = emptyList(),
    val pdfBookmarks: Map<String, Set<Int>> = emptyMap(),
    // Ultimate Desktop Pack Preferences
    val windowOpacity: Float = 0.97f,
    val windowCornerRadiusDp: Float = 12f,
    val windowShadowEnabled: Boolean = true,
    val activeProfileId: String = "profile_personal",
    val lockOverlayEnabled: Boolean = false,
    val lockPinHash: String? = null,
    val lockPinSalt: String? = null,
    val lockGreeting: String = "Welcome back",
    val hidePrivateNotesOnDesktop: Boolean = false,
    val usageTrackingEnabled: Boolean = true,
    val recentSearches: List<String> = emptyList(),
    val indexedFolderUri: String? = null,
    val desktopSortMode: String = "CUSTOM",
    val desktopViewMode: String = "ICONS",
    val slideshowFolderUri: String? = null,
    val slideshowEnabled: Boolean = false,
    val slideshowIntervalMinutes: Int = 15,
    val slideshowRandomOrder: Boolean = false,
    val slideshowCurrentIndex: Int = 0,
    val focusHideWidgets: Boolean = true,
    val focusHideSuggestions: Boolean = true,
    // Ultimate Experience 2.0 Preferences
    val aiOnlineEnabled: Boolean = false,
    val aiEndpointUrl: String = "https://api.openai.com/v1/chat/completions",
    val aiApiKey: String = "",
    val aiModelName: String = "gpt-4o-mini",
    val activeWorkspaceId: String = "ws_personal",
    val timelineTrackingEnabled: Boolean = true,
    val ebookTheme: String = "DARK", // LIGHT, DARK, SEPIA
    val ebookFontSizeSp: Float = 16f,
    val ebookLineSpacing: Float = 1.45f,
    // Ultimate Experience 3.0 Preferences
    val appLockEnabled: Boolean = false,
    val appLockTimeoutMinutes: Int = 5,
    val protectedModules: Set<String> = emptySet(),
    val a11yFontScale: Float = 1.0f,
    val a11yHighContrast: Boolean = false,
    val a11yReducedMotion: Boolean = false,
    val a11ySimplifiedDesktop: Boolean = false,
    val a11yLargeTouchTargets: Boolean = false,
    val a11yVisibleFocus: Boolean = false,
    val taskbarHeightDp: Float = 56f,
    val taskbarOpacity: Float = 0.88f,
    val iconSpacingDp: Float = 8f,
    val pomodoroFocusMin: Int = 25,
    val pomodoroShortBreakMin: Int = 5,
    val pomodoroLongBreakMin: Int = 15,
    val pomodoroSessionsBeforeLong: Int = 4,
    val pomodoroDailyGoal: Int = 4,
    val pomodoroSoundEnabled: Boolean = true,
    val localServerPort: Int = 8080,
    val localServerAutoStop: Boolean = true,
)

fun defaultDesktopShortcuts(): List<DesktopShortcut> = listOf(
    DesktopShortcut("sc_browser", "LT Browser", ShortcutKind.BUILT_IN, "BROWSER", 12f, 118f),
    DesktopShortcut("sc_explorer", "File Explorer", ShortcutKind.BUILT_IN, "FILE_EXPLORER", 12f, 222f),
    DesktopShortcut("sc_settings", "Settings", ShortcutKind.BUILT_IN, "SETTINGS", 12f, 326f),
    DesktopShortcut("sc_widgets", "Widgets", ShortcutKind.BUILT_IN, "WIDGETS_BOARD", 12f, 430f),
    DesktopShortcut("sc_paint", "LT Paint", ShortcutKind.BUILT_IN, "PAINT", 104f, 118f),
    DesktopShortcut("sc_images", "LT Photos", ShortcutKind.BUILT_IN, "IMAGE_VIEWER", 104f, 222f),
    DesktopShortcut("sc_media", "Media Player", ShortcutKind.BUILT_IN, "MEDIA_PLAYER", 104f, 326f),
    DesktopShortcut("sc_store", "LT Store", ShortcutKind.BUILT_IN, "APP_STORE", 104f, 430f),
    DesktopShortcut(
        id = "sc_folder_tools",
        label = "LT Tools",
        kind = ShortcutKind.FOLDER,
        target = "folder_tools",
        xDp = 196f,
        yDp = 118f,
        folderItems = listOf(
            "builtin:TASK_MANAGER",
            "builtin:PDF_READER",
            "builtin:ZIP_MANAGER",
            "builtin:CLIPBOARD",
            "builtin:QR_SCANNER",
            "builtin:VOICE_RECORDER",
            "builtin:BACKUP_RESTORE",
            "builtin:RECYCLE_BIN",
        ),
    ),
)

fun defaultNotes(): List<NoteItem> = listOf(
    NoteItem(
        id = "welcome_note",
        title = "Welcome to LT Windows 11 Launcher",
        content = "Built by LT Tapu Sutradhar.\n\n• Explore 20+ built-in apps in Start Menu & LT App Store.\n• Snap windows side-by-side using the Snap icon in any window title bar.\n• Switch Virtual Desktops inside Task View.\n• Visit https://github.com in LT Browser anytime.",
        updatedAtMillis = System.currentTimeMillis(),
    ),
)

class LauncherPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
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
        val KEYBOARD_SHORTCUTS_ENABLED = booleanPreferencesKey("keyboard_shortcuts_enabled")
        val VIRTUAL_DESKTOP_COUNT = intPreferencesKey("virtual_desktop_count")
        val VIRTUAL_DESKTOP_NAMES = stringPreferencesKey("virtual_desktop_names_json")
        val PINNED_APPS = stringPreferencesKey("pinned_apps_json")
        val HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
        val RECENT_ACTIONS = stringPreferencesKey("recent_actions_json")
        val DESKTOP_SHORTCUTS = stringPreferencesKey("desktop_shortcuts_json")
        val NOTES = stringPreferencesKey("notes_json")
        val CALENDAR_EVENTS = stringPreferencesKey("calendar_events_json")
        val CLIPBOARD_HISTORY = stringPreferencesKey("clipboard_history_json")
        val CLIPBOARD_PAUSED = booleanPreferencesKey("clipboard_paused")
        val SHOW_WELCOME = booleanPreferencesKey("show_welcome_banner")
        val BROWSER_SETTINGS = stringPreferencesKey("lt_browser_settings_json")
        val BROWSER_BOOKMARKS = stringPreferencesKey("lt_browser_bookmarks_json")
        val BROWSER_HISTORY = stringPreferencesKey("lt_browser_history_json")
        val BROWSER_DOWNLOADS = stringPreferencesKey("lt_browser_downloads_json")
        val BROWSER_SAVED_TABS = stringPreferencesKey("lt_browser_saved_tabs_json")
        val PDF_BOOKMARKS = stringPreferencesKey("pdf_bookmarks_json")
        val WINDOW_OPACITY = floatPreferencesKey("window_opacity")
        val WINDOW_CORNER_RADIUS = floatPreferencesKey("window_corner_radius_dp")
        val WINDOW_SHADOW_ENABLED = booleanPreferencesKey("window_shadow_enabled")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val LOCK_OVERLAY_ENABLED = booleanPreferencesKey("lock_overlay_enabled")
        val LOCK_PIN_HASH = stringPreferencesKey("lock_pin_hash")
        val LOCK_PIN_SALT = stringPreferencesKey("lock_pin_salt")
        val LOCK_GREETING = stringPreferencesKey("lock_greeting")
        val HIDE_PRIVATE_NOTES = booleanPreferencesKey("hide_private_notes_desktop")
        val USAGE_TRACKING_ENABLED = booleanPreferencesKey("usage_tracking_enabled")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches_json")
        val INDEXED_FOLDER_URI = stringPreferencesKey("indexed_folder_uri")
        val DESKTOP_SORT_MODE = stringPreferencesKey("desktop_sort_mode")
        val DESKTOP_VIEW_MODE = stringPreferencesKey("desktop_view_mode")
        val SLIDESHOW_FOLDER_URI = stringPreferencesKey("slideshow_folder_uri")
        val SLIDESHOW_ENABLED = booleanPreferencesKey("slideshow_enabled")
        val SLIDESHOW_INTERVAL_MIN = intPreferencesKey("slideshow_interval_minutes")
        val SLIDESHOW_RANDOM_ORDER = booleanPreferencesKey("slideshow_random_order")
        val SLIDESHOW_CURRENT_INDEX = intPreferencesKey("slideshow_current_index")
        val FOCUS_HIDE_WIDGETS = booleanPreferencesKey("focus_hide_widgets")
        val FOCUS_HIDE_SUGGESTIONS = booleanPreferencesKey("focus_hide_suggestions")
        val AI_ONLINE_ENABLED = booleanPreferencesKey("ai_online_enabled")
        val AI_ENDPOINT_URL = stringPreferencesKey("ai_endpoint_url")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_MODEL_NAME = stringPreferencesKey("ai_model_name")
        val ACTIVE_WORKSPACE_ID = stringPreferencesKey("active_workspace_id")
        val TIMELINE_TRACKING_ENABLED = booleanPreferencesKey("timeline_tracking_enabled")
        val EBOOK_THEME = stringPreferencesKey("ebook_theme")
        val EBOOK_FONT_SIZE_SP = floatPreferencesKey("ebook_font_size_sp")
        val EBOOK_LINE_SPACING = floatPreferencesKey("ebook_line_spacing")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_TIMEOUT_MIN = intPreferencesKey("app_lock_timeout_min")
        val PROTECTED_MODULES = stringSetPreferencesKey("protected_modules")
        val A11Y_FONT_SCALE = floatPreferencesKey("a11y_font_scale")
        val A11Y_HIGH_CONTRAST = booleanPreferencesKey("a11y_high_contrast")
        val A11Y_REDUCED_MOTION = booleanPreferencesKey("a11y_reduced_motion")
        val A11Y_SIMPLIFIED_DESKTOP = booleanPreferencesKey("a11y_simplified_desktop")
        val A11Y_LARGE_TOUCH = booleanPreferencesKey("a11y_large_touch")
        val A11Y_VISIBLE_FOCUS = booleanPreferencesKey("a11y_visible_focus")
        val TASKBAR_HEIGHT_DP = floatPreferencesKey("taskbar_height_dp")
        val TASKBAR_OPACITY = floatPreferencesKey("taskbar_opacity")
        val ICON_SPACING_DP = floatPreferencesKey("icon_spacing_dp")
        val POMO_FOCUS_MIN = intPreferencesKey("pomo_focus_min")
        val POMO_SHORT_MIN = intPreferencesKey("pomo_short_min")
        val POMO_LONG_MIN = intPreferencesKey("pomo_long_min")
        val POMO_SESSIONS_LONG = intPreferencesKey("pomo_sessions_long")
        val POMO_DAILY_GOAL = intPreferencesKey("pomo_daily_goal")
        val POMO_SOUND = booleanPreferencesKey("pomo_sound")
        val LOCAL_SERVER_PORT = intPreferencesKey("local_server_port")
        val LOCAL_SERVER_AUTO_STOP = booleanPreferencesKey("local_server_auto_stop")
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

        val vdCount = (prefs[Keys.VIRTUAL_DESKTOP_COUNT] ?: defaultSettings.virtualDesktopCount).coerceIn(1, 4)
        val vdNames = prefs[Keys.VIRTUAL_DESKTOP_NAMES]?.let(::decodeStringList)
            ?.takeIf { it.isNotEmpty() } ?: List(vdCount) { "Desktop ${it + 1}" }

        LauncherSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: defaultSettings.themeMode,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let { runCatching { AccentPreset.valueOf(it) }.getOrNull() }
                ?: defaultSettings.accentPreset,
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
            keyboardShortcutsEnabled = prefs[Keys.KEYBOARD_SHORTCUTS_ENABLED] ?: true,
            virtualDesktopCount = vdCount,
            virtualDesktopNames = vdNames,
            pinnedApps = normalizedPins,
            hiddenApps = prefs[Keys.HIDDEN_APPS] ?: defaultSettings.hiddenApps,
            recentActions = prefs[Keys.RECENT_ACTIONS]?.let(::decodeStringList) ?: defaultSettings.recentActions,
            desktopShortcuts = normalizedShortcuts,
            notes = prefs[Keys.NOTES]?.let(::decodeNotes) ?: defaultSettings.notes,
            calendarEvents = prefs[Keys.CALENDAR_EVENTS]?.let(::decodeEvents) ?: emptyList(),
            clipboardHistory = prefs[Keys.CLIPBOARD_HISTORY]?.let(::decodeClipboard) ?: emptyList(),
            clipboardPaused = prefs[Keys.CLIPBOARD_PAUSED] ?: false,
            showWelcomeBanner = prefs[Keys.SHOW_WELCOME] ?: true,
            browserSettings = prefs[Keys.BROWSER_SETTINGS]?.let(::decodeBrowserSettings) ?: BrowserSettings(),
            browserBookmarks = prefs[Keys.BROWSER_BOOKMARKS]?.let(::decodeBookmarks) ?: defaultBrowserBookmarks(),
            browserHistory = prefs[Keys.BROWSER_HISTORY]?.let(::decodeHistory) ?: emptyList(),
            browserDownloads = prefs[Keys.BROWSER_DOWNLOADS]?.let(::decodeDownloads) ?: emptyList(),
            savedBrowserTabs = prefs[Keys.BROWSER_SAVED_TABS]?.let(::decodeSavedTabs) ?: emptyList(),
            pdfBookmarks = prefs[Keys.PDF_BOOKMARKS]?.let(::decodePdfBookmarks) ?: emptyMap(),
            windowOpacity = (prefs[Keys.WINDOW_OPACITY] ?: 0.97f).coerceIn(0.60f, 1.0f),
            windowCornerRadiusDp = (prefs[Keys.WINDOW_CORNER_RADIUS] ?: 12f).coerceIn(0f, 24f),
            windowShadowEnabled = prefs[Keys.WINDOW_SHADOW_ENABLED] ?: true,
            activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "profile_personal",
            lockOverlayEnabled = prefs[Keys.LOCK_OVERLAY_ENABLED] ?: false,
            lockPinHash = prefs[Keys.LOCK_PIN_HASH],
            lockPinSalt = prefs[Keys.LOCK_PIN_SALT],
            lockGreeting = prefs[Keys.LOCK_GREETING] ?: "Welcome back",
            hidePrivateNotesOnDesktop = prefs[Keys.HIDE_PRIVATE_NOTES] ?: false,
            usageTrackingEnabled = prefs[Keys.USAGE_TRACKING_ENABLED] ?: true,
            recentSearches = prefs[Keys.RECENT_SEARCHES]?.let(::decodeStringList) ?: emptyList(),
            indexedFolderUri = prefs[Keys.INDEXED_FOLDER_URI],
            desktopSortMode = prefs[Keys.DESKTOP_SORT_MODE] ?: "CUSTOM",
            desktopViewMode = prefs[Keys.DESKTOP_VIEW_MODE] ?: "ICONS",
            slideshowFolderUri = prefs[Keys.SLIDESHOW_FOLDER_URI],
            slideshowEnabled = prefs[Keys.SLIDESHOW_ENABLED] ?: false,
            slideshowIntervalMinutes = (prefs[Keys.SLIDESHOW_INTERVAL_MIN] ?: 15).coerceIn(1, 240),
            slideshowRandomOrder = prefs[Keys.SLIDESHOW_RANDOM_ORDER] ?: false,
            slideshowCurrentIndex = prefs[Keys.SLIDESHOW_CURRENT_INDEX] ?: 0,
            focusHideWidgets = prefs[Keys.FOCUS_HIDE_WIDGETS] ?: true,
            focusHideSuggestions = prefs[Keys.FOCUS_HIDE_SUGGESTIONS] ?: true,
            aiOnlineEnabled = prefs[Keys.AI_ONLINE_ENABLED] ?: false,
            aiEndpointUrl = prefs[Keys.AI_ENDPOINT_URL] ?: "https://api.openai.com/v1/chat/completions",
            aiApiKey = prefs[Keys.AI_API_KEY] ?: "",
            aiModelName = prefs[Keys.AI_MODEL_NAME] ?: "gpt-4o-mini",
            activeWorkspaceId = prefs[Keys.ACTIVE_WORKSPACE_ID] ?: "ws_personal",
            timelineTrackingEnabled = prefs[Keys.TIMELINE_TRACKING_ENABLED] ?: true,
            ebookTheme = prefs[Keys.EBOOK_THEME] ?: "DARK",
            ebookFontSizeSp = (prefs[Keys.EBOOK_FONT_SIZE_SP] ?: 16f).coerceIn(12f, 28f),
            ebookLineSpacing = (prefs[Keys.EBOOK_LINE_SPACING] ?: 1.45f).coerceIn(1.1f, 2.2f),
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockTimeoutMinutes = (prefs[Keys.APP_LOCK_TIMEOUT_MIN] ?: 5).coerceIn(0, 60),
            protectedModules = prefs[Keys.PROTECTED_MODULES] ?: emptySet(),
            a11yFontScale = (prefs[Keys.A11Y_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.45f),
            a11yHighContrast = prefs[Keys.A11Y_HIGH_CONTRAST] ?: false,
            a11yReducedMotion = prefs[Keys.A11Y_REDUCED_MOTION] ?: false,
            a11ySimplifiedDesktop = prefs[Keys.A11Y_SIMPLIFIED_DESKTOP] ?: false,
            a11yLargeTouchTargets = prefs[Keys.A11Y_LARGE_TOUCH] ?: false,
            a11yVisibleFocus = prefs[Keys.A11Y_VISIBLE_FOCUS] ?: false,
            taskbarHeightDp = (prefs[Keys.TASKBAR_HEIGHT_DP] ?: 56f).coerceIn(48f, 76f),
            taskbarOpacity = (prefs[Keys.TASKBAR_OPACITY] ?: 0.88f).coerceIn(0.45f, 1.0f),
            iconSpacingDp = (prefs[Keys.ICON_SPACING_DP] ?: 8f).coerceIn(4f, 24f),
            pomodoroFocusMin = (prefs[Keys.POMO_FOCUS_MIN] ?: 25).coerceIn(1, 120),
            pomodoroShortBreakMin = (prefs[Keys.POMO_SHORT_MIN] ?: 5).coerceIn(1, 60),
            pomodoroLongBreakMin = (prefs[Keys.POMO_LONG_MIN] ?: 15).coerceIn(1, 90),
            pomodoroSessionsBeforeLong = (prefs[Keys.POMO_SESSIONS_LONG] ?: 4).coerceIn(2, 10),
            pomodoroDailyGoal = (prefs[Keys.POMO_DAILY_GOAL] ?: 4).coerceIn(1, 20),
            pomodoroSoundEnabled = prefs[Keys.POMO_SOUND] ?: true,
            localServerPort = (prefs[Keys.LOCAL_SERVER_PORT] ?: 8080).coerceIn(1024, 65535),
            localServerAutoStop = prefs[Keys.LOCAL_SERVER_AUTO_STOP] ?: true,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) = context.launcherDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentPreset(preset: AccentPreset) = context.launcherDataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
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
    suspend fun setKeyboardShortcutsEnabled(enabled: Boolean) = context.launcherDataStore.edit { it[Keys.KEYBOARD_SHORTCUTS_ENABLED] = enabled }
    suspend fun setVirtualDesktops(count: Int, names: List<String>) = context.launcherDataStore.edit {
        it[Keys.VIRTUAL_DESKTOP_COUNT] = count.coerceIn(1, 4)
        it[Keys.VIRTUAL_DESKTOP_NAMES] = encodeStringList(names)
    }
    suspend fun setPinnedApps(list: List<String>) = context.launcherDataStore.edit { it[Keys.PINNED_APPS] = encodeStringList(list) }
    suspend fun setHiddenApps(set: Set<String>) = context.launcherDataStore.edit { it[Keys.HIDDEN_APPS] = set }
    suspend fun setRecentActions(list: List<String>) = context.launcherDataStore.edit { it[Keys.RECENT_ACTIONS] = encodeStringList(list.take(12)) }
    suspend fun setDesktopShortcuts(list: List<DesktopShortcut>) = context.launcherDataStore.edit { it[Keys.DESKTOP_SHORTCUTS] = encodeShortcuts(list) }
    suspend fun setNotes(list: List<NoteItem>) = context.launcherDataStore.edit { it[Keys.NOTES] = encodeNotes(list) }
    suspend fun setCalendarEvents(list: List<CalendarEventItem>) = context.launcherDataStore.edit { it[Keys.CALENDAR_EVENTS] = encodeEvents(list) }
    suspend fun setClipboardHistory(list: List<ClipboardEntry>) = context.launcherDataStore.edit { it[Keys.CLIPBOARD_HISTORY] = encodeClipboard(list.take(50)) }
    suspend fun setClipboardPaused(paused: Boolean) = context.launcherDataStore.edit { it[Keys.CLIPBOARD_PAUSED] = paused }
    suspend fun dismissWelcomeBanner() = context.launcherDataStore.edit { it[Keys.SHOW_WELCOME] = false }
    suspend fun setPdfBookmarks(map: Map<String, Set<Int>>) = context.launcherDataStore.edit { it[Keys.PDF_BOOKMARKS] = encodePdfBookmarks(map) }
    suspend fun resetAllSettings() = context.launcherDataStore.edit { it.clear() }

    // LT Browser Persistence
    suspend fun setBrowserSettings(settings: BrowserSettings) = context.launcherDataStore.edit { it[Keys.BROWSER_SETTINGS] = encodeBrowserSettings(settings) }
    suspend fun setBrowserBookmarks(list: List<BrowserBookmark>) = context.launcherDataStore.edit { it[Keys.BROWSER_BOOKMARKS] = encodeBookmarks(list) }
    suspend fun setBrowserHistory(list: List<BrowserHistoryItem>) = context.launcherDataStore.edit { it[Keys.BROWSER_HISTORY] = encodeHistory(list.take(120)) }
    suspend fun setBrowserDownloads(list: List<BrowserDownloadRecord>) = context.launcherDataStore.edit { it[Keys.BROWSER_DOWNLOADS] = encodeDownloads(list.take(80)) }
    suspend fun setSavedBrowserTabs(list: List<SavedBrowserTab>) = context.launcherDataStore.edit { it[Keys.BROWSER_SAVED_TABS] = encodeSavedTabs(list.take(12)) }

    // Ultimate Desktop Pack Writers
    suspend fun setWindowAppearance(opacity: Float, cornerRadiusDp: Float, shadowEnabled: Boolean) = context.launcherDataStore.edit {
        it[Keys.WINDOW_OPACITY] = opacity.coerceIn(0.60f, 1.0f)
        it[Keys.WINDOW_CORNER_RADIUS] = cornerRadiusDp.coerceIn(0f, 24f)
        it[Keys.WINDOW_SHADOW_ENABLED] = shadowEnabled
    }
    suspend fun setActiveProfileId(id: String) = context.launcherDataStore.edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    suspend fun setLockOverlayEnabled(enabled: Boolean) = context.launcherDataStore.edit { it[Keys.LOCK_OVERLAY_ENABLED] = enabled }
    suspend fun setLockPin(hash: String?, salt: String?) = context.launcherDataStore.edit {
        if (hash == null || salt == null) { it.remove(Keys.LOCK_PIN_HASH); it.remove(Keys.LOCK_PIN_SALT) }
        else { it[Keys.LOCK_PIN_HASH] = hash; it[Keys.LOCK_PIN_SALT] = salt }
    }
    suspend fun setLockGreeting(greeting: String) = context.launcherDataStore.edit { it[Keys.LOCK_GREETING] = greeting.take(60) }
    suspend fun setHidePrivateNotesOnDesktop(hide: Boolean) = context.launcherDataStore.edit { it[Keys.HIDE_PRIVATE_NOTES] = hide }
    suspend fun setUsageTrackingEnabled(enabled: Boolean) = context.launcherDataStore.edit { it[Keys.USAGE_TRACKING_ENABLED] = enabled }
    suspend fun setRecentSearches(list: List<String>) = context.launcherDataStore.edit { it[Keys.RECENT_SEARCHES] = encodeStringList(list.take(15)) }
    suspend fun setIndexedFolderUri(uri: String?) = context.launcherDataStore.edit {
        if (uri == null) it.remove(Keys.INDEXED_FOLDER_URI) else it[Keys.INDEXED_FOLDER_URI] = uri
    }
    suspend fun setDesktopSortMode(mode: String) = context.launcherDataStore.edit { it[Keys.DESKTOP_SORT_MODE] = mode }
    suspend fun setDesktopViewMode(mode: String) = context.launcherDataStore.edit { it[Keys.DESKTOP_VIEW_MODE] = mode }
    suspend fun setSlideshowFolderUri(uri: String?) = context.launcherDataStore.edit {
        if (uri == null) it.remove(Keys.SLIDESHOW_FOLDER_URI) else it[Keys.SLIDESHOW_FOLDER_URI] = uri
    }
    suspend fun setSlideshowConfig(enabled: Boolean, intervalMinutes: Int, randomOrder: Boolean) = context.launcherDataStore.edit {
        it[Keys.SLIDESHOW_ENABLED] = enabled
        it[Keys.SLIDESHOW_INTERVAL_MIN] = intervalMinutes.coerceIn(1, 240)
        it[Keys.SLIDESHOW_RANDOM_ORDER] = randomOrder
    }
    suspend fun setSlideshowCurrentIndex(index: Int) = context.launcherDataStore.edit { it[Keys.SLIDESHOW_CURRENT_INDEX] = index.coerceAtLeast(0) }
    suspend fun setFocusPreferences(hideWidgets: Boolean, hideSuggestions: Boolean) = context.launcherDataStore.edit {
        it[Keys.FOCUS_HIDE_WIDGETS] = hideWidgets
        it[Keys.FOCUS_HIDE_SUGGESTIONS] = hideSuggestions
    }
    suspend fun setAiConfig(onlineEnabled: Boolean, endpointUrl: String, apiKey: String, modelName: String) = context.launcherDataStore.edit {
        it[Keys.AI_ONLINE_ENABLED] = onlineEnabled
        it[Keys.AI_ENDPOINT_URL] = endpointUrl.trim()
        it[Keys.AI_API_KEY] = apiKey.trim()
        it[Keys.AI_MODEL_NAME] = modelName.trim().ifBlank { "gpt-4o-mini" }
    }
    suspend fun setActiveWorkspaceId(id: String) = context.launcherDataStore.edit { it[Keys.ACTIVE_WORKSPACE_ID] = id }
    suspend fun setTimelineTrackingEnabled(enabled: Boolean) = context.launcherDataStore.edit { it[Keys.TIMELINE_TRACKING_ENABLED] = enabled }
    suspend fun setEbookPreferences(theme: String, fontSizeSp: Float, lineSpacing: Float) = context.launcherDataStore.edit {
        it[Keys.EBOOK_THEME] = theme
        it[Keys.EBOOK_FONT_SIZE_SP] = fontSizeSp.coerceIn(12f, 28f)
        it[Keys.EBOOK_LINE_SPACING] = lineSpacing.coerceIn(1.1f, 2.2f)
    }

    // Ultimate Experience 3.0 Writers
    suspend fun setAppLockConfig(enabled: Boolean, timeoutMin: Int, modules: Set<String>) = context.launcherDataStore.edit {
        it[Keys.APP_LOCK_ENABLED] = enabled
        it[Keys.APP_LOCK_TIMEOUT_MIN] = timeoutMin.coerceIn(0, 60)
        it[Keys.PROTECTED_MODULES] = modules
    }
    suspend fun setAccessibilityConfig(
        fontScale: Float,
        highContrast: Boolean,
        reducedMotion: Boolean,
        simplifiedDesktop: Boolean,
        largeTouchTargets: Boolean,
        visibleFocus: Boolean,
    ) = context.launcherDataStore.edit {
        it[Keys.A11Y_FONT_SCALE] = fontScale.coerceIn(0.85f, 1.45f)
        it[Keys.A11Y_HIGH_CONTRAST] = highContrast
        it[Keys.A11Y_REDUCED_MOTION] = reducedMotion
        it[Keys.A11Y_SIMPLIFIED_DESKTOP] = simplifiedDesktop
        it[Keys.A11Y_LARGE_TOUCH] = largeTouchTargets
        it[Keys.A11Y_VISIBLE_FOCUS] = visibleFocus
    }
    suspend fun setPersonalizationMetrics(taskbarHeightDp: Float, taskbarOpacity: Float, iconSpacingDp: Float) = context.launcherDataStore.edit {
        it[Keys.TASKBAR_HEIGHT_DP] = taskbarHeightDp.coerceIn(48f, 76f)
        it[Keys.TASKBAR_OPACITY] = taskbarOpacity.coerceIn(0.45f, 1.0f)
        it[Keys.ICON_SPACING_DP] = iconSpacingDp.coerceIn(4f, 24f)
    }
    suspend fun setPomodoroConfig(
        focusMin: Int,
        shortMin: Int,
        longMin: Int,
        sessionsBeforeLong: Int,
        dailyGoal: Int,
        soundEnabled: Boolean,
    ) = context.launcherDataStore.edit {
        it[Keys.POMO_FOCUS_MIN] = focusMin.coerceIn(1, 120)
        it[Keys.POMO_SHORT_MIN] = shortMin.coerceIn(1, 60)
        it[Keys.POMO_LONG_MIN] = longMin.coerceIn(1, 90)
        it[Keys.POMO_SESSIONS_LONG] = sessionsBeforeLong.coerceIn(2, 10)
        it[Keys.POMO_DAILY_GOAL] = dailyGoal.coerceIn(1, 20)
        it[Keys.POMO_SOUND] = soundEnabled
    }
    suspend fun setLocalServerConfig(port: Int, autoStop: Boolean) = context.launcherDataStore.edit {
        it[Keys.LOCAL_SERVER_PORT] = port.coerceIn(1024, 65535)
        it[Keys.LOCAL_SERVER_AUTO_STOP] = autoStop
    }

    // LT Backup & Restore JSON export/import
    suspend fun exportBackupJson(): String {
        val s = settingsFlow.first()
        return JSONObject().apply {
            put("app", "LT Windows 11 Launcher")
            put("version", 1)
            put("exportedAtMillis", System.currentTimeMillis())
            put("themeMode", s.themeMode.name)
            put("accentPreset", s.accentPreset.name)
            put("wallpaperPresetId", s.wallpaperPresetId)
            put("wallpaperScaleMode", s.wallpaperScaleMode.name)
            put("wallpaperDimAlpha", s.wallpaperDimAlpha.toDouble())
            put("iconSize", s.iconSize.name)
            put("taskbarAlignment", s.taskbarAlignment.name)
            put("taskbarVisible", s.taskbarVisible)
            put("taskbarAutoHide", s.taskbarAutoHide)
            put("startMenuLayout", s.startMenuLayout.name)
            put("animationsEnabled", s.animationsEnabled)
            put("use24HourClock", s.use24HourClock)
            put("showDesktopClockWidget", s.showDesktopClockWidget)
            put("keyboardShortcutsEnabled", s.keyboardShortcutsEnabled)
            put("languageLabel", s.languageLabel)
            put("virtualDesktopCount", s.virtualDesktopCount)
            put("virtualDesktopNames", JSONArray(encodeStringList(s.virtualDesktopNames)))
            put("pinnedApps", JSONArray(encodeStringList(s.pinnedApps)))
            put("hiddenApps", JSONArray(s.hiddenApps.toList()))
            put("desktopShortcuts", JSONArray(encodeShortcuts(s.desktopShortcuts)))
            put("notes", JSONArray(encodeNotes(s.notes)))
            put("calendarEvents", JSONArray(encodeEvents(s.calendarEvents)))
            put("browserSettings", JSONObject(encodeBrowserSettings(s.browserSettings)))
            put("browserBookmarks", JSONArray(encodeBookmarks(s.browserBookmarks)))
        }.toString(2)
    }

    suspend fun importBackupJson(rawJson: String): Boolean = runCatching {
        val obj = JSONObject(rawJson)
        if (obj.optString("app") != "LT Windows 11 Launcher") return false
        context.launcherDataStore.edit { prefs ->
            obj.optString("themeMode").takeIf { it.isNotBlank() }?.let { prefs[Keys.THEME_MODE] = it }
            obj.optString("accentPreset").takeIf { it.isNotBlank() }?.let { prefs[Keys.ACCENT_PRESET] = it }
            obj.optString("wallpaperPresetId").takeIf { it.isNotBlank() }?.let {
                prefs[Keys.WALLPAPER_PRESET] = it
                prefs.remove(Keys.CUSTOM_WALLPAPER_PATH)
            }
            obj.optString("wallpaperScaleMode").takeIf { it.isNotBlank() }?.let { prefs[Keys.WALLPAPER_SCALE_MODE] = it }
            if (obj.has("wallpaperDimAlpha")) prefs[Keys.WALLPAPER_DIM_ALPHA] = obj.getDouble("wallpaperDimAlpha").toFloat().coerceIn(0f, 0.5f)
            obj.optString("iconSize").takeIf { it.isNotBlank() }?.let { prefs[Keys.ICON_SIZE] = it }
            obj.optString("taskbarAlignment").takeIf { it.isNotBlank() }?.let { prefs[Keys.TASKBAR_ALIGNMENT] = it }
            if (obj.has("taskbarVisible")) prefs[Keys.TASKBAR_VISIBLE] = obj.getBoolean("taskbarVisible")
            if (obj.has("taskbarAutoHide")) prefs[Keys.TASKBAR_AUTO_HIDE] = obj.getBoolean("taskbarAutoHide")
            obj.optString("startMenuLayout").takeIf { it.isNotBlank() }?.let { prefs[Keys.START_MENU_LAYOUT] = it }
            if (obj.has("animationsEnabled")) prefs[Keys.ANIMATIONS_ENABLED] = obj.getBoolean("animationsEnabled")
            if (obj.has("use24HourClock")) prefs[Keys.USE_24_HOUR_CLOCK] = obj.getBoolean("use24HourClock")
            if (obj.has("showDesktopClockWidget")) prefs[Keys.SHOW_DESKTOP_CLOCK] = obj.getBoolean("showDesktopClockWidget")
            if (obj.has("keyboardShortcutsEnabled")) prefs[Keys.KEYBOARD_SHORTCUTS_ENABLED] = obj.getBoolean("keyboardShortcutsEnabled")
            obj.optString("languageLabel").takeIf { it.isNotBlank() }?.let { prefs[Keys.LANGUAGE_LABEL] = it }
            if (obj.has("virtualDesktopCount")) prefs[Keys.VIRTUAL_DESKTOP_COUNT] = obj.getInt("virtualDesktopCount").coerceIn(1, 4)
            obj.optJSONArray("virtualDesktopNames")?.let { prefs[Keys.VIRTUAL_DESKTOP_NAMES] = it.toString() }
            obj.optJSONArray("pinnedApps")?.let { prefs[Keys.PINNED_APPS] = it.toString() }
            obj.optJSONArray("hiddenApps")?.let { arr ->
                prefs[Keys.HIDDEN_APPS] = List(arr.length()) { arr.getString(it) }.toSet()
            }
            obj.optJSONArray("desktopShortcuts")?.let { prefs[Keys.DESKTOP_SHORTCUTS] = it.toString() }
            obj.optJSONArray("notes")?.let { prefs[Keys.NOTES] = it.toString() }
            obj.optJSONArray("calendarEvents")?.let { prefs[Keys.CALENDAR_EVENTS] = it.toString() }
            obj.optJSONObject("browserSettings")?.let { prefs[Keys.BROWSER_SETTINGS] = it.toString() }
            obj.optJSONArray("browserBookmarks")?.let { prefs[Keys.BROWSER_BOOKMARKS] = it.toString() }
        }
        true
    }.getOrDefault(false)

    private fun encodeStringList(list: List<String>): String = JSONArray().apply { list.forEach { put(it) } }.toString()
    private fun decodeStringList(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { arr.getString(it) }
    }.getOrDefault(emptyList())

    private fun encodeShortcuts(list: List<DesktopShortcut>): String = JSONArray().apply {
        list.forEach { sc ->
            put(
                JSONObject().apply {
                    put("id", sc.id); put("label", sc.label); put("kind", sc.kind.name); put("target", sc.target)
                    put("xDp", sc.xDp.toDouble()); put("yDp", sc.yDp.toDouble())
                    put("folderItems", JSONArray().apply { sc.folderItems.forEach { put(it) } })
                }
            )
        }
    }.toString()

    private fun decodeShortcuts(json: String): List<DesktopShortcut> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            val fArr = obj.optJSONArray("folderItems")
            DesktopShortcut(
                id = obj.getString("id"), label = obj.getString("label"), kind = ShortcutKind.valueOf(obj.getString("kind")),
                target = obj.getString("target"), xDp = obj.getDouble("xDp").toFloat(), yDp = obj.getDouble("yDp").toFloat(),
                folderItems = if (fArr != null) List(fArr.length()) { fArr.getString(it) } else emptyList(),
            )
        }
    }.getOrDefault(defaultDesktopShortcuts())

    private fun encodeNotes(list: List<NoteItem>): String = JSONArray().apply {
        list.forEach { n -> put(JSONObject().apply { put("id", n.id); put("title", n.title); put("content", n.content); put("updatedAtMillis", n.updatedAtMillis) }) }
    }.toString()
    private fun decodeNotes(json: String): List<NoteItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> val o = arr.getJSONObject(i); NoteItem(o.getString("id"), o.getString("title"), o.getString("content"), o.getLong("updatedAtMillis")) }
    }.getOrDefault(defaultNotes())

    private fun encodeEvents(list: List<CalendarEventItem>): String = JSONArray().apply {
        list.forEach { e -> put(JSONObject().apply { put("id", e.id); put("dateIso", e.dateIso); put("title", e.title) }) }
    }.toString()
    private fun decodeEvents(json: String): List<CalendarEventItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> val o = arr.getJSONObject(i); CalendarEventItem(o.getString("id"), o.getString("dateIso"), o.getString("title")) }
    }.getOrDefault(emptyList())

    private fun encodeClipboard(list: List<ClipboardEntry>): String = JSONArray().apply {
        list.forEach { c -> put(JSONObject().apply { put("id", c.id); put("text", c.text); put("timestampMillis", c.timestampMillis); put("pinned", c.pinned) }) }
    }.toString()
    private fun decodeClipboard(json: String): List<ClipboardEntry> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> val o = arr.getJSONObject(i); ClipboardEntry(o.getString("id"), o.getString("text"), o.getLong("timestampMillis"), o.optBoolean("pinned", false)) }
    }.getOrDefault(emptyList())

    private fun encodePdfBookmarks(map: Map<String, Set<Int>>): String = JSONObject().apply {
        map.forEach { (k, set) -> put(k, JSONArray().apply { set.forEach { put(it) } }) }
    }.toString()
    private fun decodePdfBookmarks(json: String): Map<String, Set<Int>> = runCatching {
        val obj = JSONObject(json)
        val out = mutableMapOf<String, Set<Int>>()
        obj.keys().forEach { key ->
            val arr = obj.getJSONArray(key)
            out[key] = List(arr.length()) { arr.getInt(it) }.toSet()
        }
        out
    }.getOrDefault(emptyMap())

    private fun encodeBrowserSettings(s: BrowserSettings): String = JSONObject().apply {
        put("defaultSearchEngine", s.defaultSearchEngine.name); put("newTabMode", s.newTabMode.name)
        put("customHomepageUrl", s.customHomepageUrl); put("maxActiveWebViews", s.maxActiveWebViews.coerceIn(2, 4))
        put("themeMode", s.themeMode.name); put("javaScriptEnabled", s.javaScriptEnabled)
        put("cookiesEnabled", s.cookiesEnabled); put("thirdPartyCookiesEnabled", s.thirdPartyCookiesEnabled)
        put("confirmDownloads", s.confirmDownloads); put("desktopModeDefault", s.desktopModeDefault)
        put("restoreTabsOnStartup", s.restoreTabsOnStartup)
    }.toString()
    private fun decodeBrowserSettings(json: String): BrowserSettings = runCatching {
        val obj = JSONObject(json)
        BrowserSettings(
            defaultSearchEngine = runCatching { BrowserSearchEngine.valueOf(obj.getString("defaultSearchEngine")) }.getOrDefault(BrowserSearchEngine.GOOGLE),
            newTabMode = runCatching { BrowserNewTabMode.valueOf(obj.getString("newTabMode")) }.getOrDefault(BrowserNewTabMode.SPEED_DIAL),
            customHomepageUrl = obj.optString("customHomepageUrl", "https://www.google.com"),
            maxActiveWebViews = obj.optInt("maxActiveWebViews", 3).coerceIn(2, 4),
            themeMode = runCatching { BrowserThemeMode.valueOf(obj.getString("themeMode")) }.getOrDefault(BrowserThemeMode.FOLLOW_LAUNCHER),
            javaScriptEnabled = obj.optBoolean("javaScriptEnabled", true),
            cookiesEnabled = obj.optBoolean("cookiesEnabled", true),
            thirdPartyCookiesEnabled = obj.optBoolean("thirdPartyCookiesEnabled", false),
            confirmDownloads = obj.optBoolean("confirmDownloads", true),
            desktopModeDefault = obj.optBoolean("desktopModeDefault", false),
            restoreTabsOnStartup = obj.optBoolean("restoreTabsOnStartup", true),
        )
    }.getOrDefault(BrowserSettings())

    private fun encodeBookmarks(list: List<BrowserBookmark>): String = JSONArray().apply {
        list.forEach { bm -> put(JSONObject().apply { put("id", bm.id); put("title", bm.title); put("url", bm.url); put("createdAtMillis", bm.createdAtMillis) }) }
    }.toString()
    private fun decodeBookmarks(json: String): List<BrowserBookmark> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> val o = arr.getJSONObject(i); BrowserBookmark(o.getString("id"), o.getString("title"), o.getString("url"), o.optLong("createdAtMillis", 0L)) }
    }.getOrDefault(defaultBrowserBookmarks())

    private fun encodeHistory(list: List<BrowserHistoryItem>): String = JSONArray().apply {
        list.forEach { h -> put(JSONObject().apply { put("id", h.id); put("title", h.title); put("url", h.url); put("visitedAtMillis", h.visitedAtMillis) }) }
    }.toString()
    private fun decodeHistory(json: String): List<BrowserHistoryItem> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> val o = arr.getJSONObject(i); BrowserHistoryItem(o.getString("id"), o.getString("title"), o.getString("url"), o.optLong("visitedAtMillis", 0L)) }
    }.getOrDefault(emptyList())

    private fun encodeDownloads(list: List<BrowserDownloadRecord>): String = JSONArray().apply {
        list.forEach { d ->
            put(
                JSONObject().apply {
                    put("id", d.id); put("downloadManagerId", d.downloadManagerId); put("fileName", d.fileName)
                    put("url", d.url); put("mimeType", d.mimeType); put("sizeBytes", d.sizeBytes)
                    put("timestampMillis", d.timestampMillis); put("status", d.status)
                }
            )
        }
    }.toString()
    private fun decodeDownloads(json: String): List<BrowserDownloadRecord> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            BrowserDownloadRecord(o.getString("id"), o.optLong("downloadManagerId", -1L), o.getString("fileName"), o.getString("url"), o.optString("mimeType", ""), o.optLong("sizeBytes", 0L), o.optLong("timestampMillis", 0L), o.optString("status", "Started"))
        }
    }.getOrDefault(emptyList())

    private fun encodeSavedTabs(list: List<SavedBrowserTab>): String = JSONArray().apply {
        list.forEach { t -> put(JSONObject().apply { put("title", t.title); put("url", t.url); put("isDesktopMode", t.isDesktopMode) }) }
    }.toString()
    private fun decodeSavedTabs(json: String): List<SavedBrowserTab> = runCatching {
        val arr = JSONArray(json)
        List(arr.length()) { i -> val o = arr.getJSONObject(i); SavedBrowserTab(o.optString("title", "Tab"), o.optString("url", ""), o.optBoolean("isDesktopMode", false)) }
    }.getOrDefault(emptyList())
}
